package io.github.kebabulon.simplesocial.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
//@Entity(name="User") создаст таблицу user, а это зарезервированное слово в PostgreSQL.
public class User
{
	@Id
	@GeneratedValue(strategy=GenerationType.AUTO)
	private long id;

    @NotBlank
    @Size(min = 3, max = 50)
    @Column(nullable = false, length = 50, unique = true)
	private String username;

    @NotBlank
    @Column(nullable = false)
	private String password;

    @Column(nullable = false)
	private Boolean admin = false;

    @Column(nullable = false)
	private Boolean moderator = false;

    @Column(name = "display_name", length = 60)
    private String displayName;

    @Column(name = "bio", length = 500)
    private String bio;

    @ManyToMany
    @JoinTable(
            name = "follows",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "followed_user_id")
    )
    private Set<User> following = new HashSet<>();

    @ManyToMany(mappedBy = "following")
    private Set<User> followers = new HashSet<>();

    @ManyToMany
    @JoinTable(
            name = "muted_authors",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "author_id"})
    )
    private Set<User> mutedAuthors = new HashSet<>();

    @ManyToMany
    @JoinTable(
            name = "post_likes",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "post_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "post_id"})
    )
    private Set<Post> likedPosts = new HashSet<>();

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }
    protected User(){}

	public long getId() {
		return id;
	}
	public String getUsername() {
		return username;
	}
	public String getPassword() {
		return password;
	}

    public boolean isPoweruser() {
        return admin || moderator;
    }
    public boolean isAdmin() {
        return admin;
    }
    public boolean isModerator() {
        return moderator;
    }
    public void setAdmin(boolean admin) {
        this.admin = admin;
    }
    public void setModerator(boolean moderator) {
        this.moderator = moderator;
    }

    public Set<User> getFollowers(){
        return followers;
    }
    public Set<User> getFollowing(){
        return following;
    }

    public Set<Post> getLikedPosts() {
        return likedPosts;
    }

    public void follow(User targetUser) {
        following.add(targetUser);
    }
    public boolean unfollow(User targetUser) {
        return following.remove(targetUser);
    }

    public void muteAuthor(User author) {
        mutedAuthors.add(author);
    }

    public void unmuteAuthor(User author) {
        mutedAuthors.remove(author);
    }

    public void like(Post post){
        likedPosts.add(post);
    }
    public boolean unlike(Post post){
        return likedPosts.remove(post);
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBio() {
        return bio;
    }

    public void updateProfile(String displayName, String bio) {
        this.displayName = displayName;
        this.bio = bio;
    }
}
