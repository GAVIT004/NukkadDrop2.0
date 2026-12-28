
package nukkaddrop_backend.dto;

import nukkaddrop_backend.entity.User;

public class UserResponse {

    private Long id;
    private String name;
    private String email;
    private User.Role role;
    private boolean active;

    public UserResponse(User user) {
        this.id = user.getId();
        this.name = user.getName();
        this.email = user.getEmail();
        this.role = user.getRole();
        this.active = user.isActive();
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

    public User.Role getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }
}
