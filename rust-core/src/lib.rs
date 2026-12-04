use std::collections::HashSet;
use std::sync::OnceLock;

use adblock::lists::{FilterSet, ParseOptions};
use adblock::request::Request;
use adblock::Engine;
use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use url::Url;

const FILTER_LISTS: &str = include_str!("filters.txt");

// Базовые общие селекторы скрываются сразу до срабатывания скриптов проверки
const COMMON_BAIT_SELECTORS: &[&str] = &[
    ".ad-banner",
    ".adsbox",
    ".advert",
    ".ad-container",
    ".google-ad",
    ".sponsored-content",
    ".adsbygoogle",
    ".doubleclick-ad",
    ".banner-advertisement",
    ".textAd",
    ".ad-unit",
    ".ad-wrapper",
    ".ad-slot",
    ".ads-container",
    ".ad_box",
    ".banner-ad",
    ".pub_300x250",
    ".pub_728x90",
    ".text-ad",
    "#ad-banner",
    "#adsbox",
    "#ad-container",
    "#google-ad",
    "#doubleclick-ad",
];

struct AdblockState {
    engine: Engine,
    generic_classes: HashSet<String>,
    generic_ids: HashSet<String>,
}

static STATE: OnceLock<AdblockState> = OnceLock::new();

fn is_simple_ident(s: &str) -> bool {
    !s.is_empty()
        && s.bytes()
            .all(|b| b.is_ascii_alphanumeric() || b == b'-' || b == b'_')
}

fn get_state() -> &'static AdblockState {
    STATE.get_or_init(|| {
        let mut filter_set = FilterSet::new(false);
        filter_set.add_filter_list(FILTER_LISTS, ParseOptions::default());
        let engine = Engine::from_filter_set(filter_set, true);

        let mut generic_classes = HashSet::new();
        let mut generic_ids = HashSet::new();

        for line in FILTER_LISTS.lines() {
            let trimmed = line.trim();
            if let Some(rest) = trimmed.strip_prefix("##") {
                for part in rest.split(',') {
                    let sel = part.trim();
                    if let Some(cls) = sel.strip_prefix('.') {
                        if is_simple_ident(cls) {
                            generic_classes.insert(cls.to_string());
                        }
                    } else if let Some(id) = sel.strip_prefix('#') {
                        if is_simple_ident(id) {
                            generic_ids.insert(id.to_string());
                        }
                    }
                }
            }
        }

        AdblockState {
            engine,
            generic_classes,
            generic_ids,
        }
    })
}

fn guess_resource_type(raw_url: &str, accept: &str, sec_fetch_dest: &str) -> &'static str {
    match sec_fetch_dest.trim().to_ascii_lowercase().as_str() {
        "script" => return "script",
        "style" => return "stylesheet",
        "image" => return "image",
        "font" => return "font",
        "video" | "audio" => return "media",
        "iframe" | "frame" => return "subdocument",
        "empty" => return "xmlhttprequest",
        _ => {}
    }

    let accept_lower = accept.to_ascii_lowercase();
    if accept_lower.contains("text/css") {
        return "stylesheet";
    }
    if accept_lower.contains("image/") {
        return "image";
    }
    if accept_lower.contains("font/") {
        return "font";
    }
    if accept_lower.contains("video/") || accept_lower.contains("audio/") {
        return "media";
    }
    if accept_lower.contains("javascript") {
        return "script";
    }

    let path = raw_url
        .split(['?', '#'])
        .next()
        .unwrap_or("")
        .to_ascii_lowercase();

    if path.ends_with(".js") || path.ends_with(".mjs") {
        "script"
    } else if path.ends_with(".css") {
        "stylesheet"
    } else if path.ends_with(".png")
        || path.ends_with(".jpg")
        || path.ends_with(".jpeg")
        || path.ends_with(".gif")
        || path.ends_with(".webp")
        || path.ends_with(".svg")
        || path.ends_with(".ico")
    {
        "image"
    } else if path.ends_with(".woff")
        || path.ends_with(".woff2")
        || path.ends_with(".ttf")
        || path.ends_with(".otf")
    {
        "font"
    } else if path.ends_with(".mp4")
        || path.ends_with(".webm")
        || path.ends_with(".m3u8")
        || path.ends_with(".mp3")
    {
        "media"
    } else {
        "other"
    }
}

fn check_blocked(raw_url: &str, source_url: &str, accept: &str, sec_fetch_dest: &str) -> bool {
    let state = get_state();
    let src = if source_url.is_empty() {
        "https://example.invalid/"
    } else {
        source_url
    };

    let req_type = guess_resource_type(raw_url, accept, sec_fetch_dest);
    if let Ok(request) = Request::new(raw_url, src, req_type) {
        if state.engine.check_network_request(&request).matched {
            return true;
        }
    }

    // Запросы через fetch() к скриптам или трекерам часто приходят как empty/other
    if req_type == "xmlhttprequest" || req_type == "other" {
        let fallback_type = if req_type == "other" {
            "xmlhttprequest"
        } else {
            "script"
        };
        if let Ok(request) = Request::new(raw_url, src, fallback_type) {
            if state.engine.check_network_request(&request).matched {
                return true;
            }
        }
    }

    false
}

fn append_selector(css: &mut String, seen: &mut HashSet<String>, sel: &str) {
    if !sel.is_empty()
        && !sel.contains('{')
        && !sel.contains('}')
        && !sel.contains('\n')
        && seen.insert(sel.to_string())
    {
        css.push_str(sel);
        css.push_str("{display:none!important}\n");
    }
}

fn build_cosmetic_css(page_url: &str, classes_csv: &str, ids_csv: &str) -> String {
    let state = get_state();
    let mut css = String::new();
    let mut seen = HashSet::new();

    for sel in COMMON_BAIT_SELECTORS {
        append_selector(&mut css, &mut seen, sel);
    }

    for cls in classes_csv.split(',') {
        let c = cls.trim();
        if !c.is_empty() && state.generic_classes.contains(c) {
            let sel = format!(".{c}");
            append_selector(&mut css, &mut seen, &sel);
        }
    }

    for id in ids_csv.split(',') {
        let i = id.trim();
        if !i.is_empty() && state.generic_ids.contains(i) {
            let sel = format!("#{i}");
            append_selector(&mut css, &mut seen, &sel);
        }
    }

    let resources = state.engine.url_cosmetic_resources(page_url);
    for sel in &resources.hide_selectors {
        append_selector(&mut css, &mut seen, sel);
    }

    css
}

fn process_url(raw: &str) -> String {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return "https://duckduckgo.com".to_string();
    }

    if (trimmed.starts_with("http://") || trimmed.starts_with("https://"))
        && Url::parse(trimmed).is_ok()
    {
        return trimmed.to_string();
    }

    if !trimmed.contains(char::is_whitespace) && trimmed.contains('.') {
        let candidate = format!("https://{trimmed}");
        if Url::parse(&candidate).is_ok() {
            return candidate;
        }
    }

    Url::parse_with_params("https://duckduckgo.com/", &[("q", trimmed)])
        .map(|u| u.to_string())
        .unwrap_or_else(|_| "https://duckduckgo.com".to_string())
}

fn read_jstring(env: &mut JNIEnv, input: &JString) -> String {
    env.get_string(input).map(Into::into).unwrap_or_default()
}

#[no_mangle]
pub extern "system" fn Java_com_rustbrowser_app_RustCore_initAdblock<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
) {
    let _ = get_state();
}

#[no_mangle]
pub extern "system" fn Java_com_rustbrowser_app_RustCore_normalizeUrl<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    input: JString<'local>,
) -> jstring {
    let raw = read_jstring(&mut env, &input);
    let result = process_url(&raw);
    env.new_string(result)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_rustbrowser_app_RustCore_isBlockedRequest<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    url_str: JString<'local>,
    source_url: JString<'local>,
    accept_header: JString<'local>,
    sec_fetch_dest: JString<'local>,
) -> jboolean {
    let raw_url = read_jstring(&mut env, &url_str);
    let src = read_jstring(&mut env, &source_url);
    let accept = read_jstring(&mut env, &accept_header);
    let dest = read_jstring(&mut env, &sec_fetch_dest);

    if check_blocked(&raw_url, &src, &accept, &dest) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_rustbrowser_app_RustCore_getCosmeticCss<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    page_url: JString<'local>,
    classes_csv: JString<'local>,
    ids_csv: JString<'local>,
) -> jstring {
    let url = read_jstring(&mut env, &page_url);
    let classes = read_jstring(&mut env, &classes_csv);
    let ids = read_jstring(&mut env, &ids_csv);
    let css = build_cosmetic_css(&url, &classes, &ids);
    env.new_string(css)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
            }
            
