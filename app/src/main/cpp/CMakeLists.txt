cmake_minimum_required(VERSION 3.22)

project(ashavaani_whisper C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

# Stage 3b-1: whisper.cpp must be compiled with Release optimisation even when the
# app is built in debug. AGP passes CMAKE_BUILD_TYPE=Debug, so override the debug
# flags before the subproject is added and repeat -O3 on the targets afterwards.
set(CMAKE_C_FLAGS_DEBUG "-O3 -DNDEBUG")
set(CMAKE_CXX_FLAGS_DEBUG "-O3 -DNDEBUG")
set(CMAKE_C_FLAGS_RELWITHDEBINFO "-O3 -DNDEBUG")
set(CMAKE_CXX_FLAGS_RELWITHDEBINFO "-O3 -DNDEBUG")

set(WHISPER_ROOT "${CMAKE_CURRENT_LIST_DIR}/../../../../third_party/whisper.cpp")
if (NOT EXISTS "${WHISPER_ROOT}/CMakeLists.txt")
    message(FATAL_ERROR "whisper.cpp submodule not found at ${WHISPER_ROOT}")
endif()

# One arm64-v8a .so only: build whisper + ggml as static libraries, link them into
# the JNI bridge below.
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_IS_DEV OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(WHISPER_COREML OFF CACHE BOOL "" FORCE)
set(WHISPER_OPENVINO OFF CACHE BOOL "" FORCE)
set(WHISPER_VITISAI OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_BACKEND_DL OFF CACHE BOOL "" FORCE)
set(GGML_LLAMAFILE OFF CACHE BOOL "" FORCE)
set(GGML_CCACHE OFF CACHE BOOL "" FORCE)
set(GGML_CURL OFF CACHE BOOL "" FORCE)
set(GGML_METAL OFF CACHE BOOL "" FORCE)
set(GGML_VULKAN OFF CACHE BOOL "" FORCE)
set(GGML_CUDA OFF CACHE BOOL "" FORCE)

add_subdirectory("${WHISPER_ROOT}" "${CMAKE_CURRENT_BINARY_DIR}/whisper.cpp" EXCLUDE_FROM_ALL)

foreach(target_name whisper ggml ggml-base ggml-cpu)
    if (TARGET ${target_name})
        target_compile_options(${target_name} PRIVATE -O3)
    endif()
endforeach()

add_library(ashavaani_whisper SHARED whisper_jni.cpp)

target_compile_options(ashavaani_whisper PRIVATE -O3 -fvisibility=hidden)
target_include_directories(ashavaani_whisper PRIVATE "${WHISPER_ROOT}/include")
target_link_libraries(ashavaani_whisper whisper ggml-base ggml-cpu android log)
