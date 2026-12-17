cmake_minimum_required(VERSION 3.22.1)
project(nexus_libretro_host LANGUAGES CXX)

add_library(nexus_libretro_host SHARED libretro_host.cpp)

find_library(log-lib log)

target_compile_features(nexus_libretro_host PRIVATE cxx_std_17)
target_compile_options(nexus_libretro_host PRIVATE -Wall -Wextra -Werror)
target_link_libraries(nexus_libretro_host PRIVATE ${log-lib} dl)
