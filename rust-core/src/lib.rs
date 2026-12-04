use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use url::Url;

const BLOCKED_HOSTS: &[&str] = &[
    "doubleclick.net",
    "googlesyndication.com",
    "google-analytics.com",
    "adservice.google.com",
    "mc.yandex.ru",
    "an.yandex.ru",
    "connect.facebook.net",
    "ads.twitter.com",
    "top-fwz1.mail.ru",
];

fn host_matches(host: &str, domain: &str) -> bool {
    host == domain
        || (host.len() > domain.len()
            && host.ends_with(domain)
            && host.as_bytes()[host.len() - domain.len() - 1] == b'.')
}

fn check_blocked(raw: &str) -> bool {
    let Ok(parsed) = Url::parse(raw) else {
        return false;
    };
    let Some(host) = parsed.host_str() else {
        return false;
    };
    let host_lower = host.to_ascii_lowercase();
    BLOCKED_HOSTS
        .iter()
        .any(|blocked| host_matches(&host_lower, blocked))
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

#[no_mangle]
pub extern "system" fn Java_com_rustbrowser_app_RustCore_normalizeUrl<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    input: JString<'local>,
) -> jstring {
    let raw: String = match env.get_string(&input) {
        Ok(s) => s.into(),
        Err(_) => String::new(),
    };
    let result = process_url(&raw);
    match env.new_string(result) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_rustbrowser_app_RustCore_isBlockedUrl<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    url_str: JString<'local>,
) -> jboolean {
    let raw: String = match env.get_string(&url_str) {
        Ok(s) => s.into(),
        Err(_) => return JNI_FALSE,
    };
    if check_blocked(&raw) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}
