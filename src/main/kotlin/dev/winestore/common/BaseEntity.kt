package dev.winestore.common

import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass

/**
 * Base class for JPA entities.
 *
 * Persistent properties in entities are `var` on purpose: JPA requires non-final fields.
 */
@MappedSuperclass
abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    /** The id of an entity that is known to be persisted. */
    val persistedId: Long
        get() = checkNotNull(id) { "Entity is not persisted yet" }
}
