package com.example.socialmedia.repository;

import com.example.socialmedia.model.Follower;
import com.example.socialmedia.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface FollowerRepository extends JpaRepository<Follower, Long> {
    boolean existsByFollowerAndFollowing(User follower, User following);
    Optional<Follower> findByFollowerAndFollowing(User follower, User following);
    List<Follower> findByFollowing(User following);
    List<Follower> findByFollower(User follower);
}
