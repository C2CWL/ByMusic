cmake_minimum_required(VERSION 3.22.1)
project(bymusic_oboe LANGUAGES CXX)
find_package(oboe REQUIRED CONFIG)
add_library(bymusic_oboe SHARED oboe_output.cpp)
target_compile_features(bymusic_oboe PRIVATE cxx_std_17)
target_link_libraries(bymusic_oboe PRIVATE oboe::oboe)
# Keep ELF load segments aligned to 16 KiB on both supported ABIs.
target_link_options(bymusic_oboe PRIVATE "-Wl,-z,max-page-size=16384")