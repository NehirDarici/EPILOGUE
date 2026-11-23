package com.epilogue.model;

import java.sql.Timestamp;

public class Models {

    public static class User {
        public int userId;
        public String username;
        public String email;
        public int roleId;
        public String roleCode;
        public String roleName;
        public boolean canManageBooks;
        public boolean canManageUsers;
        public String avatarType;
        public boolean isPublic;
        public String bio;
        public Timestamp createdAt;

        public String getRoleBadgeText() {
            if ("BAS_KURATOR".equalsIgnoreCase(roleCode)) {
                return "Baş Kütüphaneci (Admin)";
            } else if ("ONAYLI_YAZAR".equalsIgnoreCase(roleCode)) {
                return "Onaylı Yazar & Eleştirmen";
            }
            return "Okur";
        }

        @Override
        public String toString() {
            return username + " (" + getRoleBadgeText() + ")";
        }
    }

    public static class Book {
        public int bookId;
        public String isbn13;
        public String isbn10;
        public String title;
        public String subtitle;
        public int categoryId;
        public String categoryName;
        public String authorsText;
        public String thumbnailUrl;
        public String description;
        public int publishedYear;
        public int numPages;
        public double averageRating;
        public int ratingsCount;
        public String readingStatus = "YOK"; // OKUDUM, SU_AN_OKUYORUM, TBR, YOK
        public boolean isFavorite = false;

        public String getReadingStatusLabel() {
            if ("OKUDUM".equalsIgnoreCase(readingStatus)) {
                return "[Durum: Okudum]";
            } else if ("SU_AN_OKUYORUM".equalsIgnoreCase(readingStatus)) {
                return "[Durum: Şu An Okuyorum]";
            } else if ("TBR".equalsIgnoreCase(readingStatus)) {
                return "[Durum: TBR / Okunacak]";
            }
            return "";
        }

        public boolean isInKitapligim() {
            return "OKUDUM".equalsIgnoreCase(readingStatus) || "SU_AN_OKUYORUM".equalsIgnoreCase(readingStatus);
        }

        @Override
        public String toString() {
            return title + " - " + (authorsText != null ? authorsText : "") + " (" + publishedYear + ")";
        }
    }

    public static class EpilogueEntry {
        public int epilogueId;
        public int userId;
        public String username;
        public String userAvatar;
        public String userRoleCode;
        public String userRoleName;
        public int bookId;
        public String bookTitle;
        public String bookAuthors;
        public String bookThumbnail;
        public int rating;
        public String epilogueText;
        public Timestamp createdAt;
        public Timestamp updatedAt;

        public String getStarString() {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i <= 5; i++) {
                sb.append(i <= rating ? "(*) " : "( ) ");
            }
            return sb.toString().trim();
        }
    }

    public static class QuoteEntry {
        public int quoteId;
        public int userId;
        public String username;
        public String userAvatar;
        public int bookId;
        public String bookTitle;
        public String bookAuthors;
        public String quoteText;
        public int likeCount;
        public boolean likedByCurrentUser;
        public Timestamp createdAt;
    }

    public static class AuditLogEntry {
        public int logId;
        public String tableName;
        public String operationType;
        public String recordSummary;
        public Timestamp createdAt;
    }
}
