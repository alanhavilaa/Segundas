package mx.edu.moviles.u4firebase

/**
 * Modelo de datos para Cloud Firestore y Realtime Database.
 * Incluye las 9 claves solicitadas vinculadas al uid del usuario autenticado.
 */
data class Contact(
    var id: String = "",
    var userId: String = "",
    var nombre: String = "",
    var apellido: String = "",
    var telefono: String = "",
    var correo: String = "",
    var empresa: String = "",
    var estado: String = "",
    var ciudad: String = "",
    var direccion: String = "",
    var codigoPostal: String = ""
) {
    val fullName: String
        get() = "$nombre $apellido".trim()

    val initials: String
        get() {
            val n = nombre.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
            val a = apellido.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
            return (n + a).ifBlank { "CT" }
        }
}
