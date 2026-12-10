package ec.edu.uteq.presus.usuarios;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de la guía: register, login (JWT de 1 h) y validate. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record Registro(
            @NotBlank(message = "no puede estar vacío") @Email(message = "no es un correo válido")
            @Size(max = 120, message = "máximo 120 caracteres") String correo,
            @NotBlank(message = "no puede estar vacío") @Size(min = 3, max = 120,
                    message = "debe tener entre 3 y 120 caracteres") String nombre,
            @NotBlank(message = "no puede estar vacío") @Size(min = 8, max = 72,
                    message = "debe tener entre 8 y 72 caracteres") String contrasena,
            @NotBlank(message = "no puede estar vacío") @Pattern(regexp = "ESTUDIANTE|DIRECTOR|COORDINADOR",
                    message = "rol debe ser ESTUDIANTE, DIRECTOR o COORDINADOR") String rol) {
    }

    public record Credenciales(
            @NotBlank(message = "no puede estar vacío") String correo,
            @NotBlank(message = "no puede estar vacío") String contrasena) {
    }

    public record UsuarioVista(UUID id, String correo, String nombre, String rol) {
    }

    public record Token(String token, String tipo, long expiraEnSegundos) {
    }

    public record TokenValido(UUID id, String correo, String nombre, String rol, String expira) {
    }

    private final UsuarioRepository repositorio;
    private final ServicioJwt jwt;
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    public AuthController(UsuarioRepository repositorio, ServicioJwt jwt) {
        this.repositorio = repositorio;
        this.jwt = jwt;
    }

    @PostMapping("/register")
    public ResponseEntity<Respuesta<UsuarioVista>> registrar(@Valid @RequestBody Registro registro) {
        String correo = registro.correo().trim().toLowerCase();
        if (repositorio.existsByCorreo(correo)) {
            return ResponseEntity.status(409).body(Respuesta.de(409, null, "Ya existe un usuario con ese correo"));
        }
        Usuario nuevo = repositorio.save(new Usuario(correo, registro.nombre().trim(),
                bcrypt.encode(registro.contrasena()), registro.rol()));
        return ResponseEntity.status(201).body(Respuesta.de(201,
                new UsuarioVista(nuevo.getId(), nuevo.getCorreo(), nuevo.getNombre(), nuevo.getRol()),
                "Usuario registrado"));
    }

    @PostMapping("/login")
    public ResponseEntity<Respuesta<Token>> iniciarSesion(@Valid @RequestBody Credenciales credenciales) {
        return repositorio.findByCorreo(credenciales.correo().trim().toLowerCase())
                .filter(u -> bcrypt.matches(credenciales.contrasena(), u.getHashContrasena()))
                .map(u -> ResponseEntity.ok(Respuesta.de(200,
                        new Token(jwt.emitir(u), "Bearer", jwt.getSegundosDeVida()), "Sesión iniciada")))
                // El mismo mensaje si el correo no existe o si la contraseña está mal: no se da pistas.
                .orElseGet(() -> ResponseEntity.status(401)
                        .body(Respuesta.de(401, null, "Correo o contraseña incorrectos")));
    }

    @GetMapping("/validate")
    public ResponseEntity<Respuesta<TokenValido>> validar(
            @RequestHeader(value = "Authorization", required = false) String cabecera) {
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Respuesta.de(401, null, "Falta el token"));
        }
        try {
            Claims datos = jwt.verificar(cabecera.substring(7));
            return ResponseEntity.ok(Respuesta.de(200, new TokenValido(UUID.fromString(datos.getSubject()),
                    datos.get("correo", String.class), datos.get("nombre", String.class),
                    datos.get("rol", String.class), datos.getExpiration().toInstant().toString()), "Token válido"));
        } catch (JwtException | IllegalArgumentException e) {
            return ResponseEntity.status(401).body(Respuesta.de(401, null, "Token inválido o vencido"));
        }
    }
}
