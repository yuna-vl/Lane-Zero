package com.lanezero.model;

/**
 * Contract for objects that participate in collision detection and response.
 * <p>DRAFT: team to confirm in week 3.</p>
 */
public interface Collidable {

    /**
     * Checks whether this object overlaps with another collidable.
     *
     * @param other another collidable object
     * @return {@link CollisionResult} describing overlap and response
     */
    CollisionResult checkCollision(Collidable other);

    /**
     * Applies collision response (bounce and speed loss) to this object.
     *
     * @param result collision outcome to apply
     */
    void onCollision(CollisionResult result);
}
