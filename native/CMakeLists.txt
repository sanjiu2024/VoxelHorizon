cmake_minimum_required(VERSION 3.20)
project(voxelhorizon_native LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(voxelhorizon_native SHARED src/mesher.cpp)
target_compile_definitions(voxelhorizon_native PRIVATE VOXELHORIZON_NATIVE_BUILD)
target_include_directories(voxelhorizon_native PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include)

add_executable(voxelhorizon_mesher_bench tests/mesher_bench.cpp)
target_link_libraries(voxelhorizon_mesher_bench PRIVATE voxelhorizon_native)

if(MSVC)
    target_compile_options(voxelhorizon_native PRIVATE /O2 /EHsc /MT)
    target_compile_options(voxelhorizon_mesher_bench PRIVATE /O2 /EHsc /MT)
else()
    target_compile_options(voxelhorizon_native PRIVATE -O3 -fvisibility=hidden)
    target_compile_options(voxelhorizon_mesher_bench PRIVATE -O3)
endif()
