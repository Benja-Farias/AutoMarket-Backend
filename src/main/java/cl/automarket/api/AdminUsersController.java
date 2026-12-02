package cl.automarket.api;

import cl.automarket.model.UserAccount;
import cl.automarket.repo.UserRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.*;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/usuarios")
@SecurityRequirement(name = "bearerAuth")
public class AdminUsersController {
    private final UserRepository users;

    public AdminUsersController(UserRepository users) {
        this.users = users;
    }

    public record UserSummary(String id, String nombre, String correo, String rol, String telefono) {
        public static UserSummary from(UserAccount u) {
            return new UserSummary(u.id, u.nombre, u.email, u.rol, u.telefono);
        }
    }

    @GetMapping
    public List<UserSummary> all() {
        return users.findAll().stream()
                .sorted(Comparator.comparing(u -> u.email))
                .map(UserSummary::from).toList();
    }
}
