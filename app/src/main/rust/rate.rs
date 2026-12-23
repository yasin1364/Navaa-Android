#![cfg_attr(not(test), no_std)]

// Navaa's counter delta and elapsed-time rule, adapted from the Windows meter.
fn rate(previous: i64, current: i64, elapsed_ms: i64) -> f64 {
    if previous < 0 || current < previous || !(1..=10_000).contains(&elapsed_ms) {
        return 0.0;
    }
    (current - previous) as f64 * 1000.0 / elapsed_ms as f64
}

#[no_mangle]
pub extern "system" fn Java_app_navaa_mobile_MonitorService_rate(
    _env: *mut core::ffi::c_void,
    _class: *mut core::ffi::c_void,
    previous: i64,
    current: i64,
    elapsed_ms: i64,
) -> f64 {
    rate(previous, current, elapsed_ms)
}

#[cfg(test)]
#[test]
fn sampling_handles_resets_and_sleep() {
    assert_eq!(rate(100, 1600, 1500), 1000.0);
    assert_eq!(rate(-1, 100, 1000), 0.0);
    assert_eq!(rate(100, 10, 1000), 0.0);
    assert_eq!(rate(100, 1600, 0), 0.0);
    assert_eq!(rate(100, 1600, 10_001), 0.0);
}
