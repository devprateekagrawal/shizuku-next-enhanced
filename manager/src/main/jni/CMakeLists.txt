cmake_minimum_required(VERSION 3.31)

project("shizuku")

set(CMAKE_CXX_STANDARD 17)

add_compile_options(-Werror=format -fdata-sections -ffunction-sections -fno-exceptions -fno-rtti -fno-threadsafe-statics)

if (NOT CMAKE_BUILD_TYPE STREQUAL "Debug")
    message("Builing Release...")

    add_compile_options(-Os -flto -fvisibility=hidden -fvisibility-inlines-hidden)
    add_link_options(-flto -Wl,--exclude-libs,ALL -Wl,--gc-sections -Wl,--strip-all)
else ()
    message("Builing Debug...")

    add_definitions(-DDEBUG)
endif ()

find_package(boringssl REQUIRED CONFIG)
find_package(cxx REQUIRED CONFIG)

# The parts written in Rust, in native/: one static library, built by cargo for the ABI at hand.
# The compiler version is fixed, so that the same source gives the same APK.
set(RUST_VERSION "1.100.1")
set(RUST_CRATE "${CMAKE_CURRENT_LIST_DIR}/../../../../native")

if (ANDROID_ABI STREQUAL "arm64-v8a")
    set(RUST_TARGET aarch64-linux-android)
elseif (ANDROID_ABI STREQUAL "armeabi-v7a")
    set(RUST_TARGET armv7-linux-androideabi)
elseif (ANDROID_ABI STREQUAL "x86")
    set(RUST_TARGET i686-linux-android)
elseif (ANDROID_ABI STREQUAL "x86_64")
    set(RUST_TARGET x86_64-linux-android)
else ()
    message(FATAL_ERROR "No Rust target for ${ANDROID_ABI}")
endif ()

find_program(CARGO cargo REQUIRED)
execute_process(COMMAND ${CARGO} --version
        WORKING_DIRECTORY "${RUST_CRATE}"
        OUTPUT_VARIABLE CARGO_VERSION
        COMMAND_ERROR_IS_FATAL ANY)
if (NOT CARGO_VERSION MATCHES "^cargo ${RUST_VERSION} ")
    message(FATAL_ERROR "The native code needs Rust ${RUST_VERSION}, found: ${CARGO_VERSION}")
endif ()

set(RUST_TARGET_DIR "${CMAKE_CURRENT_BINARY_DIR}/rust")
set(RUST_LIB "${RUST_TARGET_DIR}/${RUST_TARGET}/release/libshizuku_native.a")
file(GLOB_RECURSE RUST_SOURCES CONFIGURE_DEPENDS "${RUST_CRATE}/src/*.rs")

add_custom_command(OUTPUT "${RUST_LIB}"
        COMMAND ${CARGO} build --release --locked --target ${RUST_TARGET} --target-dir "${RUST_TARGET_DIR}"
        WORKING_DIRECTORY "${RUST_CRATE}"
        DEPENDS ${RUST_SOURCES} "${RUST_CRATE}/Cargo.toml" "${RUST_CRATE}/Cargo.lock"
        VERBATIM)
add_custom_target(rust_build DEPENDS "${RUST_LIB}")

add_executable(libshizuku.so
        starter.cpp misc.cpp selinux.cpp cgroup.cpp)

target_link_libraries(libshizuku.so log cxx::cxx)

if (NOT CMAKE_BUILD_TYPE STREQUAL "Debug")
    add_custom_command(TARGET libshizuku.so POST_BUILD
            COMMAND ${CMAKE_STRIP} --remove-section=.comment "${CMAKE_LIBRARY_OUTPUT_DIRECTORY}/libshizuku.so")
endif ()

add_library(adb SHARED
        adb_pairing.cpp misc.cpp)

add_dependencies(adb rust_build)
target_link_libraries(adb log "${RUST_LIB}" boringssl::crypto_static cxx::cxx)

if (NOT CMAKE_BUILD_TYPE STREQUAL "Debug")
    add_custom_command(TARGET adb POST_BUILD
            COMMAND ${CMAKE_STRIP} --remove-section=.comment "${CMAKE_LIBRARY_OUTPUT_DIRECTORY}/libadb.so")
endif ()
