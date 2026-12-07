package com.hotelmanagement.guest;

import com.hotelmanagement.common.EntityLookup;
import com.hotelmanagement.common.PageResponse;
import com.hotelmanagement.exception.BusinessRuleException;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GuestService {

    private final GuestRepository repository;

    public GuestService(GuestRepository repository) {
        this.repository = repository;
    }

    public PageResponse<GuestResponse> list(String query, Pageable pageable) {
        return PageResponse.from(
                query == null || query.isBlank()
                        ? repository.findAll(pageable)
                        : repository.findAll(GuestSpecifications.matches(query.trim()), pageable),
                GuestResponse::from);
    }

    public GuestResponse get(Long id) {
        return GuestResponse.from(EntityLookup.require(repository, id, "Guest"));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RECEPTIONIST')")
    @Transactional
    public GuestResponse create(GuestRequest request) {
        if (repository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessRuleException("guest-email-taken",
                    "A guest with email %s already exists".formatted(request.email()));
        }
        Guest guest = new Guest(
                request.firstName(), request.lastName(), request.email(),
                request.phone(), request.nationality(), request.idDocument());
        return GuestResponse.from(repository.save(guest));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RECEPTIONIST')")
    @Transactional
    public GuestResponse update(Long id, GuestRequest request) {
        Guest guest = EntityLookup.require(repository, id, "Guest");
        guest.updateContact(
                request.firstName(), request.lastName(),
                request.phone(), request.nationality(), request.idDocument());
        return GuestResponse.from(guest);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(Long id) {
        repository.delete(EntityLookup.require(repository, id, "Guest"));
    }
}
