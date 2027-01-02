# iOS build of Agate's Whisper core: static libraries for Kotlin/Native (see native/build-ios.sh).
# Android builds the same sources through whisper/src/main/cpp/CMakeLists.txt.
cmake_minimum_required(VERSION 3.22)
project(agate_whisper_ios LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
foreach(_cfg DEBUG RELEASE RELWITHDEBINFO MINSIZEREL)
    set(CMAKE_C_FLAGS_${_cfg}   "-O3 -DNDEBUG")
    set(CMAKE_CXX_FLAGS_${_cfg} "-O3 -DNDEBUG")
endforeach()

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(GGML_METAL OFF CACHE BOOL "" FORCE)
set(GGML_BLAS OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_SERVER OFF CACHE BOOL "" FORCE)
add_subdirectory(${CMAKE_CURRENT_SOURCE_DIR}/../whisper.cpp ${CMAKE_BINARY_DIR}/whisper.cpp)

add_library(agate_whisper STATIC agate_whisper.cpp)
target_include_directories(agate_whisper PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/../whisper.cpp/include)
target_link_libraries(agate_whisper PRIVATE whisper)
