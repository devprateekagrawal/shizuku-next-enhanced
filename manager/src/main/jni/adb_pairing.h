#ifndef ADB_H
#define ADB_H

#include <cstddef>
#include <cstdint>

// The secure exchange itself, written in Rust: native/src/pairing.rs.

struct Pairing;

// The longest message the other side may send, as in pairing.rs.
static constexpr int PAIRING_MAX_MESSAGE_SIZE = 32;

// Results of pairing_new, as in pairing.rs.
enum {
    PAIRING_NEW_OK = 0,
    PAIRING_NEW_NO_CONTEXT = 1,
    PAIRING_NEW_NO_MESSAGE = 2,
};

// Results of pairing_init_cipher, as in pairing.rs.
enum {
    PAIRING_INIT_OK = 0,
    PAIRING_INIT_MESSAGE_TOO_LONG = 1,
    PAIRING_INIT_BAD_PEER_KEY = 2,
    PAIRING_INIT_HKDF_FAILED = 3,
    PAIRING_INIT_CIPHER_FAILED = 4,
};

extern "C" {
int pairing_new(bool is_client, const uint8_t *password, size_t len, Pairing **out);
const uint8_t *pairing_message(const Pairing *pairing, size_t *len);
int pairing_init_cipher(Pairing *pairing, const uint8_t *their_msg, size_t len);
size_t pairing_overhead();
bool pairing_encrypt(Pairing *pairing, const uint8_t *in, size_t in_len,
                     uint8_t *out, size_t out_len, size_t *written);
bool pairing_decrypt(Pairing *pairing, const uint8_t *in, size_t in_len,
                     uint8_t *out, size_t out_len, size_t *written);
void pairing_free(Pairing *pairing);
}

#endif // ADB_H
