path = r'd:\GitHub\eCom\src\main\java\com\build\ecom\Controllers\LoginController.java'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

# Replace role combo display
content = content.replace(
    'roleCombo.getItems().addAll("BIDDER", "SELLER", "ADMIN");',
    'roleCombo.getItems().addAll("User", "Admin");'
)
content = content.replace(
    'regRoleCombo.getItems().addAll("BIDDER", "SELLER");',
    'regRoleCombo.getItems().addAll("User");'
)

# Map display values to server roles in handleLogin
content = content.replace(
    'String role = roleCombo.getValue();',
    'String role = mapRole(roleCombo.getValue());'
)

# Map display values to server roles in handleRegister
content = content.replace(
    'String role     = regRoleCombo.getValue();',
    'String role     = mapRole(regRoleCombo.getValue());'
)

# Add mapRole method before isValidEmail
content = content.replace(
    '    private boolean isValidEmail(String email) {',
    '''    private String mapRole(String displayRole) {
        if (displayRole == null) return "BIDDER";
        return switch (displayRole) {
            case "Admin" -> "ADMIN";
            default -> "BIDDER";
        };
    }

    private boolean isValidEmail(String email) {'''
)

with open(path, 'w', encoding='utf-8') as f:
    f.write(content)
print('OK: LoginController.java updated - User/Admin combo + role mapping')