cmake_minimum_required(VERSION 3.22.1)
project(mtkrender CXX)

add_library(mtkrender SHARED native-lib.cpp vkernel.cpp memarena.cpp)

# -O3 и -ffast-math по запросу. -march=armv9-a: Cortex-A725 = ARMv9.2.
target_compile_options(mtkrender PRIVATE
    -O3 -ffast-math -march=armv9-a -fvisibility=hidden -fno-exceptions -fno-rtti -Wall)

# 16 KB page size (Android 15+)
target_link_options(mtkrender PRIVATE -Wl,-z,max-page-size=16384)

target_link_libraries(mtkrender android EGL GLESv3 log)
