# CMS (Contact Management System)

## Backend (Spring Boot, Java 21, MySQL)
1. Start MySQL (the `cms_db` database is created automatically)
2. `cd backend`, then `mvn spring-boot:run`
   - If your DB password is different: `DB_PASSWORD=yourpass mvn spring-boot:run`
3. On first start a Admin account login is created:
   `cms@cms.com` / `ChangeMe@123` (change with the CMS_EMAIL and CMS_PASSWORD env variables)

## Frontend (HTML, CSS, JS)
- Open `frontend/index.html` with Live Server or any static server
- The backend URL is in `frontend/js/api.js` (default http://localhost:8080)

## Step 1 includes
Organization signup, login, approval pending, Admin approve / reject / block.

## Step 2 includes (Organization Owner account backend)
Organization Owner account and employees work on their own organization's data only (every query is filtered by organization).
- `GET/POST /api/owner/contacts`, `PUT/DELETE /api/owner/contacts/{id}`, `POST /api/owner/contacts/import`
- `GET/POST /api/owner/groups`, `DELETE /api/owner/groups/{id}` (contacts stay, they just lose the group)
- `GET/POST /api/owner/team`, `PATCH /api/owner/team/{id}/status`, `DELETE /api/owner/team/{id}` (Organization Owner account only)
- Employees log in with the same login page (role MEMBER, title Manager or Employee)
- Admin dashboard now shows the real contact count per organization
- New tables (`contacts`, `contact_groups`) and the new `users.member_title` column are created automatically (ddl-auto=update)
