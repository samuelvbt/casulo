package dev.samuelvbt.casulo.finance.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    List<Category> findByWorkspaceIdAndArchivedAtIsNullOrderByNameAsc(UUID workspaceId);

    Optional<Category> findByIdAndWorkspaceIdAndArchivedAtIsNull(UUID id, UUID workspaceId);

    List<Category> findByWorkspaceIdAndNameIgnoreCaseAndArchivedAtIsNull(UUID workspaceId, String name);
}
