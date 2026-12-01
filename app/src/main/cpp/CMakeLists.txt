cmake_minimum_required(VERSION 3.22.1)

project(shadowgram_td CXX)

# The JNI shim talks to the C API of a prebuilt libtdjson.so and loads it with
# dlopen() at runtime. Nothing else is linked, so the app builds even before
# TDLib has been compiled (it then shows a setup screen instead of crashing).
add_library(shadowgram_td SHARED tdjson_jni.cpp)

target_compile_features(shadowgram_td PRIVATE cxx_std_17)
target_link_libraries(shadowgram_td PRIVATE log dl)
