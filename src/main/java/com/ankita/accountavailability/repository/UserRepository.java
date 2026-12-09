
package com.ankita.accountavailability.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.ankita.accountavailability.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
