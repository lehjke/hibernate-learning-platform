package ru.ormcourse.platform.catalog;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "app_users")
public class User {
  public enum Role {
    STUDENT,
    TEACHER,
    ADMIN
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank
  @Column(nullable = false)
  private String name;

  @Email
  @NotBlank
  @Column(nullable = false, unique = true)
  private String email;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Role role;

  @OneToOne(
      mappedBy = "user",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.LAZY)
  private Profile profile;

  protected User() {}

  public User(String name, String email, Role role) {
    this.name = name;
    this.email = email;
    this.role = role;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getEmail() {
    return email;
  }

  public Role getRole() {
    return role;
  }

  public void update(String name, String email) {
    this.name = name;
    this.email = email;
  }

  public Profile getProfile() {
    return profile;
  }

  public void setProfile(Profile p) {
    if (profile != null) profile.setUser(null);
    profile = p;
    if (p != null) p.setUser(this);
  }
}
