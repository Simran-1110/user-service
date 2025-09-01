package com.nuclei.user.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.Convert;
import com.nuclei.user.util.AesStringAttributeConverter;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "user_addresses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddressEntity extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private UserEntity user;

  @Column(name = "street_line1", nullable = false, length = 255)
  @Convert(converter = AesStringAttributeConverter.class)
  private String streetLine1;

  @Column(name = "street_line2", length = 255)
  @Convert(converter = AesStringAttributeConverter.class)
  private String streetLine2;

  @Column(name = "city", nullable = false, length = 120)
  private String city;

  @Column(name = "state", nullable = false, length = 120)
  private String state;

  @Column(name = "postal_code", nullable = false, length = 255)
  @Convert(converter = AesStringAttributeConverter.class)
  private String postalCode;

  @Column(name = "country", nullable = false, length = 64)
  private String country;
}


