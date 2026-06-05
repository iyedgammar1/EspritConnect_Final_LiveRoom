package tn.esprit.connect.linkedin.dto;

/**
 * Returned after a successful in-app LinkedIn sign-in. Carries the profile data
 * used to auto-fill the registration form (name, photo, date of birth).
 */
public record LinkedInLoginResponse(
        String message,
        String firstName,
        String lastName,
        String pictureUrl,
        String dateOfBirth
) {}
