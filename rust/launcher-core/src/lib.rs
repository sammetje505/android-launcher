use jni::objects::{JClass, JIntArray, JObjectArray, JString};
use jni::sys::{jint, jintArray};
use jni::JNIEnv;
use std::ptr;

/// Luminance / contrast monochrome conversion matching the Compose ColorMatrix pipeline:
/// desaturate with Rec.709 coefficients, then apply contrast 1.6 with midpoint offset.
#[inline]
fn monochrome_pixel(pixel: i32) -> i32 {
    let p = pixel as u32;
    let a = (p >> 24) & 0xff;
    if a == 0 {
        return 0;
    }
    let r = ((p >> 16) & 0xff) as f32;
    let g = ((p >> 8) & 0xff) as f32;
    let b = (p & 0xff) as f32;
    let gray = 0.213 * r + 0.715 * g + 0.072 * b;
    let v = (1.6 * gray - 77.0).clamp(0.0, 255.0) as u32;
    ((a << 24) | (v << 16) | (v << 8) | v) as i32
}

fn monochrome_pixels(pixels: &[i32]) -> Vec<i32> {
    pixels.iter().map(|&p| monochrome_pixel(p)).collect()
}

fn is_subsequence(query: &str, text: &str) -> bool {
    let mut q = query.chars();
    let mut current = match q.next() {
        Some(c) => c,
        None => return true,
    };
    for c in text.chars() {
        if c == current {
            match q.next() {
                Some(next) => current = next,
                None => return true,
            }
        }
    }
    false
}

fn search_indices(query: &str, items: &[String], limit: usize) -> Vec<i32> {
    let q = query.trim().to_lowercase();
    if q.is_empty() || limit == 0 {
        return Vec::new();
    }
    let mut scored: Vec<(i32, usize)> = Vec::new();
    for (idx, item) in items.iter().enumerate() {
        let s = item.to_lowercase();
        let score = if s == q {
            1000
        } else if s.starts_with(&q) {
            700 - (s.len().saturating_sub(q.len()).min(200) as i32)
        } else if let Some(pos) = s.find(&q) {
            400 - (pos.min(150) as i32)
        } else if is_subsequence(&q, &s) {
            120
        } else {
            continue;
        };
        scored.push((score, idx));
    }
    scored.sort_by(|a, b| b.0.cmp(&a.0).then(a.1.cmp(&b.1)));
    scored
        .into_iter()
        .take(limit)
        .map(|(_, idx)| idx as i32)
        .collect()
}

fn sort_indices_by_labels(labels: &[String]) -> Vec<i32> {
    let keys: Vec<String> = labels.iter().map(|s| s.to_lowercase()).collect();
    let mut order: Vec<usize> = (0..labels.len()).collect();
    order.sort_by(|&a, &b| keys[a].cmp(&keys[b]).then(a.cmp(&b)));
    order.into_iter().map(|i| i as i32).collect()
}

fn empty_int_array(env: &mut JNIEnv) -> jintArray {
    match env.new_int_array(0) {
        Ok(arr) => arr.into_raw(),
        Err(_) => ptr::null_mut(),
    }
}

fn to_jint_array(env: &mut JNIEnv, values: Vec<i32>) -> jintArray {
    let len = values.len() as i32;
    let arr = match env.new_int_array(len) {
        Ok(a) => a,
        Err(_) => return ptr::null_mut(),
    };
    if !values.is_empty() {
        let ints: Vec<jint> = values.into_iter().map(|v| v as jint).collect();
        if env.set_int_array_region(&arr, 0, &ints).is_err() {
            return ptr::null_mut();
        }
    }
    arr.into_raw()
}

/// Monochrome conversion for an ARGB_8888 pixel buffer.
#[no_mangle]
pub extern "system" fn Java_com_minimalist_launcher_nativecore_NativeCore_nativeMonochromePixels(
    mut env: JNIEnv,
    _class: JClass,
    pixels: JIntArray,
) -> jintArray {
    let len = match env.get_array_length(&pixels) {
        Ok(n) => n as usize,
        Err(_) => return empty_int_array(&mut env),
    };
    if len == 0 {
        return empty_int_array(&mut env);
    }
    let mut input = vec![0i32; len];
    if env.get_int_array_region(&pixels, 0, &mut input).is_err() {
        return empty_int_array(&mut env);
    }
    let out = monochrome_pixels(&input);
    to_jint_array(&mut env, out)
}

/// Ranked fuzzy search over string items (apps/contacts).
#[no_mangle]
pub extern "system" fn Java_com_minimalist_launcher_nativecore_NativeCore_nativeSearchIndices(
    mut env: JNIEnv,
    _class: JClass,
    query: JString,
    items: JObjectArray,
    limit: jint,
) -> jintArray {
    let q: String = match env.get_string(&query) {
        Ok(s) => s.into(),
        Err(_) => return empty_int_array(&mut env),
    };
    let len = match env.get_array_length(&items) {
        Ok(n) => n as usize,
        Err(_) => return empty_int_array(&mut env),
    };
    let mut labels = Vec::with_capacity(len);
    for i in 0..len {
        let label: String = match env.get_object_array_element(&items, i as i32) {
            Ok(obj) => {
                let jstr = JString::from(obj);
                let value: String = match env.get_string(&jstr) {
                    Ok(s) => s.into(),
                    Err(_) => String::new(),
                };
                value
            }
            Err(_) => String::new(),
        };
        labels.push(label);
    }
    let out = search_indices(&q, &labels, limit.max(0) as usize);
    to_jint_array(&mut env, out)
}

/// Sort indices by lowercase label, preserving original order for equal labels.
#[no_mangle]
pub extern "system" fn Java_com_minimalist_launcher_nativecore_NativeCore_nativeSortIndicesByLabel(
    mut env: JNIEnv,
    _class: JClass,
    labels: JObjectArray,
) -> jintArray {
    let len = match env.get_array_length(&labels) {
        Ok(n) => n as usize,
        Err(_) => return empty_int_array(&mut env),
    };
    let mut items = Vec::with_capacity(len);
    for i in 0..len {
        let label: String = match env.get_object_array_element(&labels, i as i32) {
            Ok(obj) => {
                let jstr = JString::from(obj);
                let value: String = match env.get_string(&jstr) {
                    Ok(s) => s.into(),
                    Err(_) => String::new(),
                };
                value
            }
            Err(_) => String::new(),
        };
        items.push(label);
    }
    let out = sort_indices_by_labels(&items);
    to_jint_array(&mut env, out)
}
