use std::sync::OnceLock;

use adblock::lists::{FilterSet, ParseOptions};
use adblock::request::Request;
use adblock::Engine;
use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use url::Url;

const FILTER_LISTS: &str = include_str!("filters.txt");
static ENGINE: OnceLock<Engine> = OnceLock::new();

fn get_engine() -> &'static Engine {
    ENGINE.get_or_init(|| {
        let mut filter_set = FilterSet::new(false);
        filter_set.add_filter_list(FILTER_LISTS, ParseOptions::default());
        Engine::from_filter_set(filter_set, true)
    })
}

fn guess_resource_type(raw_url: &str, accept: &str) -> &'static str {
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

fn check_blocked(raw_url: &str, source_url: &str, accept: &str) -> bool {
    let src = if source_url.is_empty() {
        raw_url
    } else {
        source_url
    };
    let req_type = guess_resource_type(raw_url, accept);
    let Ok(request) = Request::new(raw_url, src, req_type) else {
        return false;
    };
    get_engine().check_network_request(&request).matched
}

fn build_cosmetic_css(page_url: &str) -> String {
    let Some(engine) = ENGINE.get() else {
        return String::new();
    };
    let resources = engine.url_cosmetic_resources(page_url);
    if resources.hide_selectors.is_empty() {
        return String::new();
    }
    let mut css = String::new();
    for sel in &resources.hide_selectors {
        if !sel.is_empty()
            && !sel.contains('{')
            && !sel.contains('}')
            && !sel.contains('\n')
        {
            css.push_str(sel);
            css.push_str("{display:none!important}\n");
        }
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
    let _ = get_engine();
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
) -> jboolean {
    let raw_url = read_jstring(&mut env, &url_str);
    let src = read_jstring(&mut env, &source_url);
    let accept = read_jstring(&mut env, &accept_header);

    if check_blocked(&raw_url, &src, &accept) {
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
) -> jstring {
    let url = read_jstring(&mut env, &page_url);
    let css = build_cosmetic_css(&url);
    env.new_string(css)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
    }
            
