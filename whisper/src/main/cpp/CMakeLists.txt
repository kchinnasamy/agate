cmake_minimum_required(VERSION 3.22)
project(agate_whisper LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Whisper is unusably slow without optimisation, so every build type gets -O3.
foreach(_cfg DEBUG RELEASE RELWITHDEBINFO MINSIZEREL)
    set(CMAKE_C_FLAGS_${_cfg}   "-O3 -DNDEBUG")
    set(CMAKE_CXX_FLAGS_${_cfg} "-O3 -DNDEBUG")
endforeach()

set(NATIVE ${CMAKE_CURRENT_SOURCE_DIR}/../../../../native)
add_subdirectory(${NATIVE}/whisper.cpp ${CMAKE_BINARY_DIR}/whisper.cpp)

add_library(agate_whisper SHARED agate_whisper_jni.cpp ${NATIVE}/agate_whisper/agate_whisper.cpp)
find_library(log-lib log)
target_include_directories(agate_whisper PRIVATE ${NATIVE}/agate_whisper ${NATIVE}/whisper.cpp/include)
target_link_libraries(agate_whisper PRIVATE whisper ${log-lib})
