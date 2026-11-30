package com.eventsapp.user.repository;

import com.eventsapp.user.model.Role;
import com.eventsapp.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByRole(Role role);

    List<User> findAllByOrderByIdAsc();

    long countByRole(Role role);
}
