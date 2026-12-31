
package nukkaddrop_backend.service;

import nukkaddrop_backend.entity.Delivery;
import nukkaddrop_backend.entity.Order;
import nukkaddrop_backend.repository.DeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;

    public DeliveryService(DeliveryRepository deliveryRepository) {
        this.deliveryRepository = deliveryRepository;
    }

    @Transactional
    public Delivery assignDelivery(Order order) {

        if (order == null || order.getId() == null) {
            throw new IllegalArgumentException(
                    "A saved order is required"
            );
        }

        if (order.getDeliveryAddress() == null ||
                order.getDeliveryAddress().isBlank()) {
            throw new IllegalStateException(
                    "Order delivery address is required"
            );
        }

        Delivery delivery = deliveryRepository
                .findByOrderId(order.getId())
                .orElseGet(Delivery::new);

        // Initialize a new delivery or preserve existing progress.
        if (delivery.getId() == null) {
            delivery.setStatus(Delivery.DeliveryStatus.ASSIGNED);
        } else {

            if (delivery.getStatus() != Delivery.DeliveryStatus.PENDING &&
                    delivery.getStatus() != Delivery.DeliveryStatus.ASSIGNED) {

                throw new IllegalStateException(
                        "Delivery has already progressed and cannot be reassigned"
                );
            }

            if (delivery.getStatus() == Delivery.DeliveryStatus.PENDING) {
                delivery.setStatus(Delivery.DeliveryStatus.ASSIGNED);
            }
        }

        delivery.setOrder(order);

        // Copy the original address supplied by the shopkeeper.
        delivery.setDeliveryAddress(order.getDeliveryAddress());

        // Preserve the original assignment timestamp.
        if (delivery.getAssignedAt() == null) {
            delivery.setAssignedAt(LocalDateTime.now());
        }

        order.setDelivery(delivery);

        return deliveryRepository.save(delivery);
    }

    @Transactional
    public Delivery markDelivered(Order order) {

        if (order == null || order.getId() == null) {
            throw new IllegalArgumentException(
                    "A saved order is required"
            );
        }

        // Lock delivery row to prevent concurrent updates.
        Delivery delivery = deliveryRepository
                .findByOrderIdForUpdate(order.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "Delivery record not found for this order"
                ));

        if (delivery.getStatus() != Delivery.DeliveryStatus.IN_TRANSIT) {
            throw new IllegalStateException(
                    "Delivery must be IN_TRANSIT before it can be marked DELIVERED"
            );
        }

        delivery.setStatus(Delivery.DeliveryStatus.DELIVERED);
        delivery.setDeliveredAt(LocalDateTime.now());

        order.setDelivery(delivery);

        return deliveryRepository.save(delivery);
    }
}
