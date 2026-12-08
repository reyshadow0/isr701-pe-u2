package ec.edu.uteq.presus.solicitudes;

import java.util.UUID;

/** Lo que viene en el JWT: sub (id del usuario), nombre, correo y rol. */
public record UsuarioToken(UUID id, String nombre, String correo, String rol) {

    public boolean esEstudiante() {
        return "ESTUDIANTE".equals(rol);
    }

    public boolean esCoordinador() {
        return "COORDINADOR".equals(rol);
    }
}
