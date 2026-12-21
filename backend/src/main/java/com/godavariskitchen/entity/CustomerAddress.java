package com.godavariskitchen.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "customer_addresses",
        indexes = {
                @Index(
                        name = "idx_customer_address_user",
                        columnList = "user_id"
                ),
                @Index(
                        name = "idx_customer_address_active",
                        columnList = "active"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerAddress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * CUSTOMER
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_customer_address_user"
            )
    )
    private User user;

    /*
     * ADDRESS DETAILS
     */
    @Column(nullable = false, length = 100)
    private String addressLine1;

    @Column(length = 100)
    private String addressLine2;

    @Column(nullable = false, length = 50)
    private String city;

    @Column(nullable = false, length = 50)
    private String state;

    @Column(nullable = false, length = 10)
    private String pincode;

    @Column(nullable = false, length = 50)
    @Builder.Default
    private String country = "India";

    /*
     * ADDRESS TYPE
     */
    @Column(length = 30)
    private String addressType;

    /*
     * DEFAULT ADDRESS
     */
    @Column(nullable = false)
    @Builder.Default
    private Boolean defaultAddress = false;

    /*
     * SOFT DELETE / ACTIVE STATUS
     */
    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    /*
     * AUDIT TIMESTAMPS
     */
    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();
}