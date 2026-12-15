use jni::{objects::{JObject, JString}, sys::jint, JNIEnv};
fn classify(value: &str) -> i32 {
 let Some((scheme, _)) = value.split_once(':') else { return 0; };
 if scheme.eq_ignore_ascii_case("https") { 1 } else if scheme.eq_ignore_ascii_case("content") { 2 } else { 0 }
}
#[no_mangle]
pub extern "system" fn Java_io_vesper_cinema_Obsidian_nativeClassify(mut env: JNIEnv, _object: JObject, value: JString) -> jint {
 let result = match env.get_string(&value) { Ok(s) => classify(&s.to_string_lossy()), Err(_) => 0 };
 result
}
