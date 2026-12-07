package com.hotelmanagement.common;

import com.hotelmanagement.exception.ResourceNotFoundException;
import org.springframework.data.repository.CrudRepository;

/** Small helper that turns an empty {@code findById} into the app's 404 exception. */
public final class EntityLookup {

    private EntityLookup() {
    }

    public static <T, ID> T require(CrudRepository<T, ID> repository, ID id, String entityName) {
        return repository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of(entityName, id));
    }
}
