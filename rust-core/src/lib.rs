pub mod api;
pub mod db;
pub mod error;
pub mod formatting;
pub mod models;
pub mod netting;
pub mod parser;
pub mod whatsapp;

use std::panic::{catch_unwind, AssertUnwindSafe};
use std::sync::{Mutex, OnceLock};

use jni::objects::{JClass, JString};
use jni::sys::jstring;
use jni::JNIEnv;

use crate::db::BukasDb;

static DB_INSTANCE: OnceLock<Mutex<BukasDb>> = OnceLock::new();

fn make_jstring(env: &mut JNIEnv<'_>, value: &str) -> jstring {
    match env.new_string(value) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_bukas_app_core_BukasNativeBridge_nativeInit<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    db_path: JString<'local>,
) -> jstring {
    let result = catch_unwind(AssertUnwindSafe(|| {
        let path: String = match env.get_string(&db_path) {
            Ok(p) => p.into(),
            Err(e) => {
                return serde_json::json!({ "ok": false, "error": format!("Invalid dbPath: {}", e) })
                    .to_string()
            }
        };
        if DB_INSTANCE.get().is_some() {
            return r#"{"ok":true,"data":{"initialized":true,"reused":true}}"#.to_string();
        }
        match BukasDb::open(&path) {
            Ok(db) => {
                let _ = DB_INSTANCE.set(Mutex::new(db));
                r#"{"ok":true,"data":{"initialized":true,"reused":false}}"#.to_string()
            }
            Err(e) => serde_json::json!({ "ok": false, "error": e.to_string() }).to_string(),
        }
    }));

    match result {
        Ok(msg) => make_jstring(&mut env, &msg),
        Err(_) => make_jstring(&mut env, r#"{"ok":false,"error":"Panic during nativeInit"}"#),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_bukas_app_core_BukasNativeBridge_nativeCall<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    request_json: JString<'local>,
) -> jstring {
    let result = catch_unwind(AssertUnwindSafe(|| {
        let req_str: String = match env.get_string(&request_json) {
            Ok(s) => s.into(),
            Err(e) => {
                return serde_json::json!({ "ok": false, "error": format!("Invalid request JSON: {}", e) })
                    .to_string()
            }
        };
        let Some(mutex) = DB_INSTANCE.get() else {
            return r#"{"ok":false,"error":"Database belum diinisialisasi"}"#.to_string();
        };
        let mut guard = match mutex.lock() {
            Ok(g) => g,
            Err(_) => {
                return r#"{"ok":false,"error":"Database mutex poisoned"}"#.to_string();
            }
        };
        api::dispatch(&mut guard, &req_str)
    }));

    match result {
        Ok(msg) => make_jstring(&mut env, &msg),
        Err(_) => make_jstring(&mut env, r#"{"ok":false,"error":"Panic during nativeCall"}"#),
    }
}
