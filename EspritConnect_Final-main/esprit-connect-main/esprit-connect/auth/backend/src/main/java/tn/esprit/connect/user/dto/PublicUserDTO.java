package tn.esprit.connect.user.dto;

import tn.esprit.connect.user.UserEntity;

public record PublicUserDTO(Long id, String firstName, String lastName, String avatarUrl) {
    public static PublicUserDTO from(UserEntity u) {
        return new PublicUserDTO(u.getId(), u.getFirstName(), u.getLastName(), u.getAvatarUrl());
    }
}
