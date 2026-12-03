package ru.avtopark.to.user;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.avtopark.to.common.ConflictException;
import ru.avtopark.to.common.NotFoundException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserDtos.Response> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(UserDtos.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public UserDtos.Response get(Long id) {
        return UserDtos.Response.from(load(id));
    }

    @Transactional(readOnly = true)
    public UserDtos.Response getByUsername(String username) {
        return repository.findByUsernameIgnoreCase(username)
                .map(UserDtos.Response::from)
                .orElseThrow(() -> new NotFoundException("Пользователь " + username + " не найден"));
    }

    @Transactional
    public UserDtos.Response create(UserDtos.CreateRequest req) {
        if (repository.existsByUsernameIgnoreCase(req.username())) {
            throw new ConflictException("Пользователь с логином '" + req.username() + "' уже существует");
        }
        AppUser user = new AppUser();
        user.setUsername(req.username().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName());
        user.setEmail(blankToNull(req.email()));
        user.setRole(req.role());
        user.setEnabled(true);
        return UserDtos.Response.from(repository.save(user));
    }

    /** Самостоятельная регистрация: всегда роль DISPATCHER, повышает только администратор. */
    @Transactional
    public UserDtos.Response register(UserDtos.RegisterRequest req) {
        return create(new UserDtos.CreateRequest(req.username(), req.password(), req.fullName(), req.email(),
                Role.DISPATCHER));
    }

    @Transactional
    public UserDtos.Response update(Long id, UserDtos.UpdateRequest req, String currentUsername) {
        AppUser user = load(id);
        boolean selfEdit = user.getUsername().equalsIgnoreCase(currentUsername);
        boolean losesAdmin = user.getRole() == Role.ADMIN
                && (req.role() != Role.ADMIN || !req.enabled());
        if (losesAdmin && selfEdit) {
            throw new ConflictException("Нельзя снять с себя роль администратора или отключить свою учётную запись");
        }
        if (losesAdmin && user.isEnabled() && repository.countByRoleAndEnabledTrue(Role.ADMIN) <= 1) {
            throw new ConflictException("В системе должен остаться хотя бы один активный администратор");
        }
        user.setFullName(req.fullName());
        user.setEmail(blankToNull(req.email()));
        user.setRole(req.role());
        user.setEnabled(req.enabled());
        if (req.password() != null && !req.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(req.password()));
        }
        return UserDtos.Response.from(user);
    }

    @Transactional
    public void delete(Long id, String currentUsername) {
        AppUser user = load(id);
        if (user.getUsername().equalsIgnoreCase(currentUsername)) {
            throw new ConflictException("Нельзя удалить собственную учётную запись");
        }
        if (user.getRole() == Role.ADMIN && user.isEnabled()
                && repository.countByRoleAndEnabledTrue(Role.ADMIN) <= 1) {
            throw new ConflictException("Нельзя удалить последнего активного администратора");
        }
        repository.delete(user);
    }

    private AppUser load(Long id) {
        return repository.findById(id).orElseThrow(() -> NotFoundException.of("Пользователь", id));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
