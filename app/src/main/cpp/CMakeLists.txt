cmake_minimum_required(VERSION 3.22.1)
project(mindkeep_llama LANGUAGES C CXX)

include(FetchContent)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_LLAMAFILE OFF CACHE BOOL "" FORCE)
set(GGML_CPU_KLEIDIAI OFF CACHE BOOL "" FORCE)
set(GGML_BACKEND_DL OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(LLAMA_OPENSSL OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS ON CACHE BOOL "" FORCE)

FetchContent_Declare(
    llama_cpp
    GIT_REPOSITORY https://github.com/ggml-org/llama.cpp.git
    GIT_TAG 0c8a9726cb38c1136401241f965f21be0368a6fb
    GIT_SHALLOW FALSE
)
FetchContent_MakeAvailable(llama_cpp)

add_library(mindkeep_llama SHARED native-lib.cpp)
target_compile_features(mindkeep_llama PRIVATE cxx_std_17)
target_include_directories(mindkeep_llama PRIVATE ${llama_cpp_SOURCE_DIR}/include)
target_link_libraries(mindkeep_llama PRIVATE llama android log)
