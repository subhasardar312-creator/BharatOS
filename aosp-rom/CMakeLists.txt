cmake_minimum_required(VERSION 3.16)
project(BharatOSNativeModules LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

add_library(bharat_hw_hal STATIC
    hardware/bharat/libbharat_hw/bharat_hw_hal.cpp
)
target_include_directories(bharat_hw_hal PUBLIC hardware/bharat/libbharat_hw)
target_compile_options(bharat_hw_hal PRIVATE -Wall -Wextra -Werror)

add_library(bharat_boot_watchdog STATIC
    system/bharatos_bootd/bharat_boot_watchdog.cpp
)
target_include_directories(bharat_boot_watchdog PUBLIC system/bharatos_bootd)
target_compile_options(bharat_boot_watchdog PRIVATE -Wall -Wextra -Werror)

add_library(bharat_recovery_engine STATIC
    bootable/recovery/bharat_recovery_engine.cpp
)
target_include_directories(bharat_recovery_engine PUBLIC bootable/recovery)
target_compile_options(bharat_recovery_engine PRIVATE -Wall -Wextra -Werror)

enable_testing()
add_executable(bharat_native_tests tests/bharat_native_tests.cpp)
target_link_libraries(bharat_native_tests PRIVATE
    bharat_hw_hal
    bharat_boot_watchdog
    bharat_recovery_engine
)
add_test(NAME BharatNativeHostTests COMMAND bharat_native_tests)
