package ru.ormcourse.platform.catalog;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "profiles")
public class Profile {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false, unique = true)
  private User user;

  private String bio;
  private String avatarUrl;

  protected Profile() {}

  public Profile(String bio, String avatarUrl) {
    this.bio = bio;
    this.avatarUrl = avatarUrl;
  }

  public Long getId() {
    return id;
  }

  public String getBio() {
    return bio;
  }

  public String getAvatarUrl() {
    return avatarUrl;
  }

  void setUser(User user) {
    this.user = user;
  }

  public void update(String bio, String avatarUrl) {
    this.bio = bio;
    this.avatarUrl = avatarUrl;
  }
}
