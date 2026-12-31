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

# The parts written in Rust, in native/, built by cargo for the ABI at hand.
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

file(GLOB_RECURSE RUST_SOURCES CONFIGURE_DEPENDS "${RUST_CRATE}/src/*.rs")

# Builds the crate with one of its features and links the result into a target. A program that
# is all Rust has the library as its only source.
function(link_rust target feature)
    set(dir "${CMAKE_CURRENT_BINARY_DIR}/rust-${feature}")
    set(lib "${dir}/${RUST_TARGET}/release/libshizuku_native.a")
    set(features ${feature})
    if (CMAKE_BUILD_TYPE STREQUAL "Debug")
        string(APPEND features ",debug")
    endif ()
    add_custom_command(OUTPUT "${lib}"
            COMMAND ${CARGO} build --release --locked --features ${features} --target ${RUST_TARGET} --target-dir "${dir}"
            WORKING_DIRECTORY "${RUST_CRATE}"
            DEPENDS ${RUST_SOURCES} "${RUST_CRATE}/Cargo.toml" "${RUST_CRATE}/Cargo.lock"
            VERBATIM)
    add_custom_target(rust_${feature} DEPENDS "${lib}")
    add_dependencies(${target} rust_${feature})
    target_sources(${target} PRIVATE "${lib}")
    target_link_libraries(${target} "${lib}")
endfunction()

add_executable(libshizuku.so)
set_target_properties(libshizuku.so PROPERTIES LINKER_LANGUAGE CXX)

link_rust(libshizuku.so starter)
target_link_libraries(libshizuku.so log)

if (NOT CMAKE_BUILD_TYPE STREQUAL "Debug")
    add_custom_command(TARGET libshizuku.so POST_BUILD
            COMMAND ${CMAKE_STRIP} --remove-section=.comment "${CMAKE_LIBRARY_OUTPUT_DIRECTORY}/libshizuku.so")
endif ()

add_library(adb SHARED
        adb_pairing.cpp)

link_rust(adb pairing)
target_link_libraries(adb log boringssl::crypto_static cxx::cxx)

if (NOT CMAKE_BUILD_TYPE STREQUAL "Debug")
    add_custom_command(TARGET adb POST_BUILD
            COMMAND ${CMAKE_STRIP} --remove-section=.comment "${CMAKE_LIBRARY_OUTPUT_DIRECTORY}/libadb.so")
endif ()
