use thiserror::Error;

#[derive(Debug, Error)]
pub enum BukasError {
    #[error("Database error: {0}")]
    Db(#[from] rusqlite::Error),

    #[error("JSON error: {0}")]
    Json(#[from] serde_json::Error),

    #[error("Data tidak ditemukan: {0}")]
    NotFound(String),

    #[error("Input tidak valid: {0}")]
    Validation(String),
}

pub type Result<T> = std::result::Result<T, BukasError>;
