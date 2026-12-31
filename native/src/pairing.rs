//! The secure exchange behind "pair with a code": SPAKE2 turns the six digits into a shared
//! secret, HKDF turns that into a key, and AES-128-GCM protects what the two sides then send.
//!
//! The algorithms are BoringSSL's. This module owns the state around them and the order they
//! run in. The names, the info string and the nonce layout are fixed by adbd on the phone.

use core::ffi::{c_int, c_void};
use core::ptr::{null, NonNull};
use core::slice;

use crate::{free, malloc};

const SPAKE2_MAX_MSG_SIZE: usize = 32;
const SPAKE2_MAX_KEY_SIZE: usize = 64;
const ROLE_ALICE: c_int = 0;
const ROLE_BOB: c_int = 1;
const AEAD_DEFAULT_TAG_LENGTH: usize = 0;
const AES_128_KEY_SIZE: usize = 16;
const GCM_NONCE_SIZE: usize = 12;

// adbd counts the terminating zero as part of each name, but not as part of the info string.
const CLIENT: &[u8] = b"adb pair client\0";
const SERVER: &[u8] = b"adb pair server\0";
const KEY_INFO: &[u8] = b"adb pairing_auth aes-128-gcm key";

/// Result of `pairing_new`; the values are repeated in `adb_pairing.h`.
const NEW_OK: c_int = 0;
const NEW_NO_CONTEXT: c_int = 1;
const NEW_NO_MESSAGE: c_int = 2;

/// Result of `pairing_init_cipher`; the values are repeated in `adb_pairing.h`.
const INIT_OK: c_int = 0;
const INIT_MESSAGE_TOO_LONG: c_int = 1;
const INIT_BAD_PEER_KEY: c_int = 2;
const INIT_HKDF_FAILED: c_int = 3;
const INIT_CIPHER_FAILED: c_int = 4;

/// BoringSSL's objects, only ever held by pointer.
type Spake2 = c_void;
type AeadCtx = c_void;
type Aead = c_void;
type Digest = c_void;

extern "C" {
    fn SPAKE2_CTX_new(
        role: c_int,
        my_name: *const u8,
        my_name_len: usize,
        their_name: *const u8,
        their_name_len: usize,
    ) -> *mut Spake2;
    fn SPAKE2_CTX_free(ctx: *mut Spake2);
    fn SPAKE2_generate_msg(
        ctx: *mut Spake2,
        out: *mut u8,
        out_len: *mut usize,
        max_out_len: usize,
        password: *const u8,
        password_len: usize,
    ) -> c_int;
    fn SPAKE2_process_msg(
        ctx: *mut Spake2,
        out_key: *mut u8,
        out_key_len: *mut usize,
        max_out_key_len: usize,
        their_msg: *const u8,
        their_msg_len: usize,
    ) -> c_int;

    fn EVP_sha256() -> *const Digest;
    fn HKDF(
        out_key: *mut u8,
        out_len: usize,
        digest: *const Digest,
        secret: *const u8,
        secret_len: usize,
        salt: *const u8,
        salt_len: usize,
        info: *const u8,
        info_len: usize,
    ) -> c_int;

    fn EVP_aead_aes_128_gcm() -> *const Aead;
    fn EVP_AEAD_max_overhead(aead: *const Aead) -> usize;
    fn EVP_AEAD_CTX_new(
        aead: *const Aead,
        key: *const u8,
        key_len: usize,
        tag_len: usize,
    ) -> *mut AeadCtx;
    fn EVP_AEAD_CTX_free(ctx: *mut AeadCtx);
    fn EVP_AEAD_CTX_seal(
        ctx: *const AeadCtx,
        out: *mut u8,
        out_len: *mut usize,
        max_out_len: usize,
        nonce: *const u8,
        nonce_len: usize,
        input: *const u8,
        input_len: usize,
        ad: *const u8,
        ad_len: usize,
    ) -> c_int;
    fn EVP_AEAD_CTX_open(
        ctx: *const AeadCtx,
        out: *mut u8,
        out_len: *mut usize,
        max_out_len: usize,
        nonce: *const u8,
        nonce_len: usize,
        input: *const u8,
        input_len: usize,
        ad: *const u8,
        ad_len: usize,
    ) -> c_int;
}

/// AES-128-GCM under the agreed key, freed with its owner.
struct Cipher(NonNull<AeadCtx>);

impl Cipher {
    fn new(key: &[u8; AES_128_KEY_SIZE]) -> Option<Self> {
        let ctx = unsafe {
            EVP_AEAD_CTX_new(
                EVP_aead_aes_128_gcm(),
                key.as_ptr(),
                key.len(),
                AEAD_DEFAULT_TAG_LENGTH,
            )
        };
        NonNull::new(ctx).map(Cipher)
    }
}

impl Drop for Cipher {
    fn drop(&mut self) {
        unsafe { EVP_AEAD_CTX_free(self.0.as_ptr()) }
    }
}

/// A SPAKE2 exchange in progress, freed with its owner.
struct Exchange(NonNull<Spake2>);

impl Exchange {
    fn new(is_client: bool) -> Option<Self> {
        let (role, me, them) = if is_client {
            (ROLE_ALICE, CLIENT, SERVER)
        } else {
            (ROLE_BOB, SERVER, CLIENT)
        };
        let ctx = unsafe { SPAKE2_CTX_new(role, me.as_ptr(), me.len(), them.as_ptr(), them.len()) };
        NonNull::new(ctx).map(Exchange)
    }
}

impl Drop for Exchange {
    fn drop(&mut self) {
        unsafe { SPAKE2_CTX_free(self.0.as_ptr()) }
    }
}

/// Each direction numbers its messages from zero, and the number is the nonce.
fn nonce(sequence: u64) -> [u8; GCM_NONCE_SIZE] {
    let mut nonce = [0; GCM_NONCE_SIZE];
    let (counter, _) = nonce.split_at_mut(size_of::<u64>());
    counter.copy_from_slice(&sequence.to_ne_bytes());
    nonce
}

pub struct Pairing {
    exchange: Exchange,
    message: [u8; SPAKE2_MAX_MSG_SIZE],
    message_len: usize,
    cipher: Option<Cipher>,
    sent: u64,
    received: u64,
}

impl Pairing {
    fn new(is_client: bool, password: &[u8]) -> Result<Self, c_int> {
        let exchange = Exchange::new(is_client).ok_or(NEW_NO_CONTEXT)?;
        let mut message = [0; SPAKE2_MAX_MSG_SIZE];
        let mut message_len = 0;
        let status = unsafe {
            SPAKE2_generate_msg(
                exchange.0.as_ptr(),
                message.as_mut_ptr(),
                &mut message_len,
                message.len(),
                password.as_ptr(),
                password.len(),
            )
        };
        if status != 1 || message_len == 0 {
            return Err(NEW_NO_MESSAGE);
        }
        Ok(Pairing {
            exchange,
            message,
            message_len,
            cipher: None,
            sent: 0,
            received: 0,
        })
    }

    fn init_cipher(&mut self, their_msg: &[u8]) -> c_int {
        if their_msg.len() > SPAKE2_MAX_MSG_SIZE {
            return INIT_MESSAGE_TOO_LONG;
        }

        let mut secret = [0; SPAKE2_MAX_KEY_SIZE];
        let mut secret_len = 0;
        let status = unsafe {
            SPAKE2_process_msg(
                self.exchange.0.as_ptr(),
                secret.as_mut_ptr(),
                &mut secret_len,
                secret.len(),
                their_msg.as_ptr(),
                their_msg.len(),
            )
        };
        if status != 1 {
            return INIT_BAD_PEER_KEY;
        }

        let mut key = [0; AES_128_KEY_SIZE];
        let status = unsafe {
            HKDF(
                key.as_mut_ptr(),
                key.len(),
                EVP_sha256(),
                secret.as_ptr(),
                secret_len,
                null(),
                0,
                KEY_INFO.as_ptr(),
                KEY_INFO.len(),
            )
        };
        if status != 1 {
            return INIT_HKDF_FAILED;
        }

        self.cipher = Cipher::new(&key);
        if self.cipher.is_some() {
            INIT_OK
        } else {
            INIT_CIPHER_FAILED
        }
    }

    /// The number only moves on after a success, so a failed message can be sent again.
    fn encrypt(&mut self, input: &[u8], out: &mut [u8]) -> Option<usize> {
        let cipher = self.cipher.as_ref()?;
        let nonce = nonce(self.sent);
        let mut written = 0;
        let status = unsafe {
            EVP_AEAD_CTX_seal(
                cipher.0.as_ptr(),
                out.as_mut_ptr(),
                &mut written,
                out.len(),
                nonce.as_ptr(),
                nonce.len(),
                input.as_ptr(),
                input.len(),
                null(),
                0,
            )
        };
        if status == 0 {
            return None;
        }
        self.sent = self.sent.wrapping_add(1);
        Some(written)
    }

    fn decrypt(&mut self, input: &[u8], out: &mut [u8]) -> Option<usize> {
        let cipher = self.cipher.as_ref()?;
        let nonce = nonce(self.received);
        let mut written = 0;
        let status = unsafe {
            EVP_AEAD_CTX_open(
                cipher.0.as_ptr(),
                out.as_mut_ptr(),
                &mut written,
                out.len(),
                nonce.as_ptr(),
                nonce.len(),
                input.as_ptr(),
                input.len(),
                null(),
                0,
            )
        };
        if status == 0 {
            return None;
        }
        self.received = self.received.wrapping_add(1);
        Some(written)
    }
}

/// A caller's buffer; an empty one may come with a null pointer, which a slice may not have.
unsafe fn bytes<'a>(ptr: *const u8, len: usize) -> &'a [u8] {
    if ptr.is_null() || len == 0 {
        &[]
    } else {
        slice::from_raw_parts(ptr, len)
    }
}

unsafe fn bytes_mut<'a>(ptr: *mut u8, len: usize) -> &'a mut [u8] {
    if ptr.is_null() || len == 0 {
        &mut []
    } else {
        slice::from_raw_parts_mut(ptr, len)
    }
}

/// Reports a length the way the C++ side reads it: whether there is one, and how much.
unsafe fn report(result: Option<usize>, written: *mut usize) -> bool {
    match result {
        Some(len) => {
            *written = len;
            true
        }
        None => false,
    }
}

/// Starts an exchange and puts it in `out`. Returns one of the `NEW_` values; `out` is only
/// written on `NEW_OK`.
///
/// # Safety
/// `password` must be readable for `len` bytes, and `out` must be writable.
#[no_mangle]
pub unsafe extern "C" fn pairing_new(
    is_client: bool,
    password: *const u8,
    len: usize,
    out: *mut *mut Pairing,
) -> c_int {
    match Pairing::new(is_client, bytes(password, len)) {
        Ok(pairing) => {
            let place = malloc(size_of::<Pairing>()).cast::<Pairing>();
            if place.is_null() {
                return NEW_NO_CONTEXT;
            }
            place.write(pairing);
            *out = place;
            NEW_OK
        }
        Err(status) => status,
    }
}

/// The message to send to the other side. It lives as long as `pairing` does.
///
/// # Safety
/// `pairing` must come from `pairing_new`, and `len` must be writable.
#[no_mangle]
pub unsafe extern "C" fn pairing_message(pairing: *const Pairing, len: *mut usize) -> *const u8 {
    let pairing = &*pairing;
    *len = pairing.message_len;
    pairing.message.as_ptr()
}

/// Takes the other side's message and derives the key. Returns one of the `INIT_` values.
///
/// # Safety
/// `pairing` must come from `pairing_new`; `their_msg` must be readable for `len` bytes.
#[no_mangle]
pub unsafe extern "C" fn pairing_init_cipher(
    pairing: *mut Pairing,
    their_msg: *const u8,
    len: usize,
) -> c_int {
    (*pairing).init_cipher(bytes(their_msg, len))
}

/// How many bytes an encrypted message can be longer than the plain one.
#[no_mangle]
pub extern "C" fn pairing_overhead() -> usize {
    unsafe { EVP_AEAD_max_overhead(EVP_aead_aes_128_gcm()) }
}

/// # Safety
/// `pairing` must come from `pairing_new`, the buffers must cover their lengths without
/// overlapping, and `written` must be writable.
#[no_mangle]
pub unsafe extern "C" fn pairing_encrypt(
    pairing: *mut Pairing,
    input: *const u8,
    input_len: usize,
    out: *mut u8,
    out_len: usize,
    written: *mut usize,
) -> bool {
    let result = (*pairing).encrypt(bytes(input, input_len), bytes_mut(out, out_len));
    report(result, written)
}

/// # Safety
/// As for `pairing_encrypt`.
#[no_mangle]
pub unsafe extern "C" fn pairing_decrypt(
    pairing: *mut Pairing,
    input: *const u8,
    input_len: usize,
    out: *mut u8,
    out_len: usize,
    written: *mut usize,
) -> bool {
    let result = (*pairing).decrypt(bytes(input, input_len), bytes_mut(out, out_len));
    report(result, written)
}

/// # Safety
/// `pairing` must come from `pairing_new` and must not be used afterwards.
#[no_mangle]
pub unsafe extern "C" fn pairing_free(pairing: *mut Pairing) {
    if !pairing.is_null() {
        pairing.drop_in_place();
        free(pairing.cast());
    }
}
