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

fn normalize(value: &str) -> Vec<char> {
 value.chars().flat_map(char::to_lowercase).map(|c| if c=='ё' {'е'} else {c}).filter(|c| c.is_alphanumeric()).take(160).collect()
}
fn similarity(query: &str, title: &str) -> i32 {
 let a=normalize(query); let b=normalize(title);
 if a.is_empty() || b.is_empty() {return 0}
 if a==b {return 100}
 if a.len()<=b.len() && b.windows(a.len()).any(|w|w==a.as_slice()) {return 86}
 if a.len()<4 {return 0}
 let mut row:Vec<usize>=(0..=b.len()).collect();
 for (i,x) in a.iter().enumerate() {
  let mut prev=row[0];row[0]=i+1;
  for (j,y) in b.iter().enumerate() {
   let old=row[j+1];
   row[j+1]=(row[j]+1).min(old+1).min(prev+usize::from(x!=y));
   prev=old;
  }
 }
 let distance=row[b.len()]; let len=a.len().max(b.len());
 if distance>2 || distance*4>len {return 0}
 (80-distance*40/len) as i32
}
#[no_mangle]
pub extern "system" fn Java_io_vesper_cinema_Obsidian_nativeScore(mut env: JNIEnv, _object: JObject, query: JString, title: JString) -> jint {
 let q:String=match env.get_string(&query) {Ok(s)=>s.to_string_lossy().into_owned(),Err(_)=>return 0};
 let t:String=match env.get_string(&title) {Ok(s)=>s.to_string_lossy().into_owned(),Err(_)=>return 0};
 similarity(&q,&t)
}
#[cfg(test)]
mod tests {
 use super::*;
 #[test] fn exact_and_cyrillic(){assert_eq!(similarity("Интерстеллар","ИНТЕРСТЕЛЛАР"),100);assert_eq!(similarity("слезы стали","Слёзы стали"),100);}
 #[test] fn typo_and_unrelated(){assert!(similarity("Интерстелар","Интерстеллар")>=65);assert_eq!(similarity("Дюна","Интерстеллар"),0);}
 #[test] fn partial(){assert_eq!(similarity("звездные","Звёздные войны"),86);}
}
