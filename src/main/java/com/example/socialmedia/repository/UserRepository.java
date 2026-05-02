package com.example.socialmedia.repository;

import com.example.socialmedia.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    @Query("SELECT u FROM User u WHERE u.role != 'ROLE_ADMIN' " +
           "AND (LOWER(u.username) LIKE LOWER(CONCAT('%',:q,'%')) " +
           "OR LOWER(u.fullName) LIKE LOWER(CONCAT('%',:q,'%')))")
    List<User> searchUsers(@Param("q") String query);

    List<User> findByBanned(boolean banned);
}
