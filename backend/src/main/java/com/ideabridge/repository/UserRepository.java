package com.ideabridge.repository;

import com.ideabridge.entity.AccountStatus;
import com.ideabridge.entity.Role;
import com.ideabridge.entity.User;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findAllByRole(Role role);

    @Query("SELECT u.accountStatus FROM User u WHERE LOWER(u.email) = LOWER(:email)")
    Optional<AccountStatus> findAccountStatusByEmailIgnoreCase(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    long countByAccountStatus(AccountStatus accountStatus);

    List<User> findTop5ByOrderByCreatedAtDescIdDesc();

    @Query("""
            SELECT u FROM User u
            WHERE (:status IS NULL OR u.accountStatus = :status)
              AND (
                :keyword IS NULL
                OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY u.createdAt DESC, u.id DESC
            """)
    Page<User> searchUsersForAdmin(
            @Param("keyword") String keyword,
            @Param("status") AccountStatus status,
            Pageable pageable
    );
}
