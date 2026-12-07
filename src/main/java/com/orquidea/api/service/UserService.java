package com.orquidea.api.service;

import com.orquidea.api.exception.InvalidRequestException;
import com.orquidea.api.exception.OperationNotAllowedException;
import com.orquidea.api.model.Role;
import com.orquidea.api.model.User;
import com.orquidea.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private static final String MENSAJE_CONTRASENA_INCORRECTA = "La contraseña es incorrecta.";
    private static final String MENSAJE_UNICO_SUPERADMIN =
            "No puedes eliminar la cuenta del único superadministrador de la plataforma.";

    private final UserRepository userRepository;
    private final PasswordEncoder codificadorContrasenas;
    private final EmailNotificationService notificacionServicio;

    /**
     * Crea el primer SUPERADMINISTRADOR si todavía no existe ninguno.
     * No modifica cuentas existentes, así que es seguro ejecutarlo en cada arranque.
     */
    @Transactional
    public void asegurarSuperadministradorInicial(String nombre, String apellido, String correo, String contrasena) {
        if (userRepository.existsByRol(Role.SUPERADMINISTRADOR)) {
            return;
        }
        String correoNormalizado = AuthService.normalizarCorreo(correo);
        if (userRepository.existsByCorreo(correoNormalizado)) {
            log.warn("No se creó el superadministrador inicial: el correo {} ya pertenece a otro usuario", correoNormalizado);
            return;
        }
        userRepository.save(User.builder()
                .nombre(nombre)
                .apellido(apellido)
                .correo(correoNormalizado)
                .contrasenaHash(codificadorContrasenas.encode(contrasena))
                .rol(Role.SUPERADMINISTRADOR)
                .build());
        log.info("Superadministrador inicial creado: {}", correoNormalizado);
    }

    /**
     * El usuario autenticado elimina su propia cuenta (App Store 5.1.1(v) y Google Play). Se borra la fila del
     * usuario con sus datos personales; la base de datos deja sus reportes de avistamiento como anónimos y borra su
     * código de recuperación. El único superadministrador habilitado no puede eliminarse, para no dejar la plataforma
     * sin quien administre cuentas. Avisa por correo una vez confirmada la transacción.
     */
    @Transactional
    public void eliminarCuentaPropia(UUID idUsuario, String contrasena) {
        User usuario = userRepository.findById(idUsuario)
                .orElseThrow(() -> new InsufficientAuthenticationException("Sesión no válida"));
        // 400 y no 401: la sesión es válida y la app no debe tratarlo como sesión vencida
        if (!codificadorContrasenas.matches(contrasena, usuario.getContrasenaHash())) {
            throw new InvalidRequestException(MENSAJE_CONTRASENA_INCORRECTA);
        }
        if (usuario.getRol() == Role.SUPERADMINISTRADOR
                && userRepository.countByRolAndHabilitadoTrue(Role.SUPERADMINISTRADOR) <= 1) {
            throw new OperationNotAllowedException(MENSAJE_UNICO_SUPERADMIN);
        }
        String correo = usuario.getCorreo();
        String nombre = usuario.getNombre();
        userRepository.delete(usuario);
        userRepository.flush();
        log.info("Cuenta eliminada por su titular: {}", idUsuario);
        alConfirmar(() -> notificacionServicio.notificarEliminacionCuenta(correo, nombre));
    }

    private static void alConfirmar(Runnable accion) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                accion.run();
            }
        });
    }
}
