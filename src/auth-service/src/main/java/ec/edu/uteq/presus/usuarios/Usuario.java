package ec.edu.uteq.presus.usuarios;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Cuenta de usuario. La contraseña nunca se guarda: solo su hash BCrypt. */
@Entity
@Table(name = "usuarios")
public class Usuario {

    // El id va en el JWT como «sub»: el contrato de Solicitudes lo usa como id del estudiante (UUID).
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String hashContrasena;

    @Column(nullable = false, length = 20)
    private String rol;

    @Column(nullable = false)
    private Instant creado;

    protected Usuario() {
        // lo pide JPA
    }

    public Usuario(String correo, String nombre, String hashContrasena, String rol) {
        this.correo = correo;
        this.nombre = nombre;
        this.hashContrasena = hashContrasena;
        this.rol = rol;
        this.creado = Instant.now();
    }

    public UUID getId() { return id; }
    public String getCorreo() { return correo; }
    public String getNombre() { return nombre; }
    public String getHashContrasena() { return hashContrasena; }
    public String getRol() { return rol; }
}
