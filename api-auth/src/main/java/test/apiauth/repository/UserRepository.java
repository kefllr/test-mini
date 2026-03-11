package test.apiauth.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import test.apiauth.model.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository <User, UUID> {
    Optional<User> findByEmail(String email);
}
