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
fn latin(text: &[char]) -> String {
 let mut out=String::new();
 for &c in text {
  out.push_str(match c {
   'а'=>"a",'б'=>"b",'в'=>"v",'г'=>"g",'д'=>"d",'е'=>"e",'ж'=>"zh",'з'=>"z",'и'=>"i",'й'=>"y",
   'к'=>"k",'л'=>"l",'м'=>"m",'н'=>"n",'о'=>"o",'п'=>"p",'р'=>"r",'с'=>"s",'т'=>"t",'у'=>"u",
   'ф'=>"f",'х'=>"kh",'ц'=>"ts",'ч'=>"ch",'ш'=>"sh",'щ'=>"shch",'ь'|'ъ'=>"",'ы'=>"y",'э'=>"e",
   'ю'=>"yu",'я'=>"ya", _=>{out.push(c); continue}
  });
 }
 out
}
fn similarity(query: &str, title: &str) -> i32 {
 let a=normalize(query); let b=normalize(title);
 if a.is_empty() || b.is_empty() {return 0}
 if a==b {return 100}
 if a.len()<=b.len() && b.windows(a.len()).any(|w|w==a.as_slice()) {return 86}
 if a.len()>=3 && a[0].is_ascii()!=b[0].is_ascii() {
    let q=latin(&a);let t=latin(&b);
    if q.len()>=3 && t.contains(&q){return if t==q{93}else{79}}
 }
 if a.len()<4 {return 0}
 if a.len().abs_diff(b.len())>2 {return 0}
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
 #[test] fn guard(){assert_eq!(similarity("Дюна","Дюна: часть вторая"),86);assert_eq!(similarity("дюны","Нечто очень длинное"),0);assert_eq!(classify("http://x"),0);}
 #[test] fn transliteration(){assert_eq!(similarity("nachalo","Начало"),93);assert_eq!(similarity("moskva","Москва слезам не верит"),79);assert_eq!(similarity("ъьь","test"),0);}
 #[test] fn partial(){assert_eq!(similarity("звездные","Звёздные войны"),86);}
}
