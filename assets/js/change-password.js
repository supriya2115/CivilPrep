
const changePasswordForm = document.getElementById("change-password-form");

changePasswordForm.addEventListener("submit", async function (event) {
    event.preventDefault();

    const currentPassword = document.getElementById("current-password").value;
    const newPassword = document.getElementById("new-password").value;
    const confirmPassword = document.getElementById("confirm-password").value;
    const message = document.getElementById("password-message");

    if (newPassword !== confirmPassword) {
        message.textContent = "New passwords do not match.";
        message.className = "text-danger mb-3";
        return;
    }

    if (newPassword.length < 6 || newPassword.length > 72) {
        message.textContent = "Password must contain 6 to 72 characters.";
        message.className = "text-danger mb-3";
        return;
    }

    try {
        const response = await CivilPrepApi.request(
            '/api/students/me/change-password',
            {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    currentPassword: currentPassword,
                    newPassword: newPassword
                })
            }
        );

        const result = await CivilPrepApi.readJson(response);

        if (!response.ok) {
            if (response.status === 401) {
                window.location.href = "login.html";
                return;
            }

            throw new Error(result.message || 'Unable to change password.');
        }

        message.textContent = "Password changed successfully!";
        message.className = "text-success mb-3";

        changePasswordForm.reset();

    } catch (error) {
        message.textContent = "Unable to change password. Check your current password.";
        message.className = "text-danger mb-3";
        console.error(error);
    }
});
