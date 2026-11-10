// Los plugins se declaran aquí una sola vez y cada módulo aplica los que necesita
plugins {
    alias(libs.plugins.android.aplicacion) apply false
    alias(libs.plugins.android.kmp.libreria) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serializacion) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}
