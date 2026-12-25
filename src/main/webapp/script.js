function validateForm() {
    let inputs = document.querySelectorAll("input[type='text']");
    for (let i = 0; i < inputs.length; i++) {
        if (inputs[i].value.trim() === "") {
            alert("Please fill out all fields properly!");
            return false;
        }
    }
    return true;
}
