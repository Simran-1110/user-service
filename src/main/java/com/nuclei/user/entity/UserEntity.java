package com.nuclei.user.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EntityListeners;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.OneToMany;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import com.nuclei.user.listener.UserEntityListener;
import javax.persistence.Convert;
import com.nuclei.user.util.AesStringAttributeConverter;
import java.util.List;
import java.util.ArrayList;

@Entity
@Table(name = "users", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"email_hash"}),
    @UniqueConstraint(columnNames = {"user_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"passwordHash", "email"}) // Exclude sensitive fields
@EntityListeners(UserEntityListener.class)
public class UserEntity extends Auditable {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false, unique = true, length = 32)
  private String userId;

  @Column(name = "full_name", nullable = false, length = 200)
  private String fullName;

  @Column(name = "email", nullable = false, unique = false, length = 255)
  @Convert(converter = AesStringAttributeConverter.class)
  private String email;

  @Column(name = "email_hash", nullable = false, unique = true, length = 64)
  private String emailHash;

  @Column(name = "phone", length = 255)
  @Convert(converter = AesStringAttributeConverter.class)
  private String phone;

  @Column(name = "gender", length = 50)
  private String gender;

  @Column(name = "role", length = 50)
  private String role;

  @Column(name = "password_hash", nullable = false, length = 255)
  private String passwordHash;

  @OneToMany(mappedBy = "user")
  @Builder.Default
  private List<AddressEntity> addresses = new ArrayList<>();
}
