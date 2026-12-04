package com.securevault.repository;

import com.securevault.entity.Credential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CredentialRepository extends JpaRepository<Credential, Long> {

    List<Credential> findByUserId(Long userId);

    Optional<Credential> findByIdAndUserId(Long id, Long userId);

    List<Credential> findByUserIdAndCategory_Id(Long userId, Long categoryId);

    // Full-text search + Offset Pagination + Sorting
    @Query(
            value = """
                    SELECT *
                    FROM credentials c
                    WHERE c.user_id = :userId
                    AND (
                        :searchTerm IS NULL
                        OR BTRIM(:searchTerm) = ''
                        OR to_tsvector(
                            'simple',
                            COALESCE(c.title, '') || ' ' ||
                            COALESCE(c.website, '')
                        ) @@ plainto_tsquery('simple', :searchTerm)
                    )
                    ORDER BY
                        CASE WHEN :sortBy = 'updatedAt' AND :direction = 'ASC'
                            THEN c.updated_at END ASC,
                        CASE WHEN :sortBy = 'updatedAt' AND :direction = 'DESC'
                            THEN c.updated_at END DESC,
                        CASE WHEN :sortBy = 'createdAt' AND :direction = 'ASC'
                            THEN c.created_at END ASC,
                        CASE WHEN :sortBy = 'createdAt' AND :direction = 'DESC'
                            THEN c.created_at END DESC,
                        CASE WHEN :sortBy = 'title' AND :direction = 'ASC'
                            THEN c.title END ASC,
                        CASE WHEN :sortBy = 'title' AND :direction = 'DESC'
                            THEN c.title END DESC,
                        CASE WHEN :sortBy = 'id' AND :direction = 'ASC'
                            THEN c.id END ASC,
                        CASE WHEN :sortBy = 'id' AND :direction = 'DESC'
                            THEN c.id END DESC,
                        c.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(*)
                    FROM credentials c
                    WHERE c.user_id = :userId
                    AND (
                        :searchTerm IS NULL
                        OR BTRIM(:searchTerm) = ''
                        OR to_tsvector(
                            'simple',
                            COALESCE(c.title, '') || ' ' ||
                            COALESCE(c.website, '')
                        ) @@ plainto_tsquery('simple', :searchTerm)
                    )
                    """,
            nativeQuery = true
    )
    Page<Credential> searchCredentials(
            @Param("userId") Long userId,
            @Param("searchTerm") String searchTerm,
            @Param("sortBy") String sortBy,
            @Param("direction") String direction,
            Pageable pageable
    );

    // Cursor Pagination
    @Query(
            value = """
                    SELECT *
                    FROM credentials c
                    WHERE c.user_id = :userId
                    AND (:cursor IS NULL OR c.id < :cursor)
                    AND (
                        :searchTerm IS NULL
                        OR BTRIM(:searchTerm) = ''
                        OR to_tsvector(
                            'simple',
                            COALESCE(c.title, '') || ' ' ||
                            COALESCE(c.website, '')
                        ) @@ plainto_tsquery('simple', :searchTerm)
                    )
                    ORDER BY c.id DESC
                    """,
            nativeQuery = true
    )
    List<Credential> findNextCredentials(
            @Param("userId") Long userId,
            @Param("cursor") Long cursor,
            @Param("searchTerm") String searchTerm,
            Pageable pageable
    );
}