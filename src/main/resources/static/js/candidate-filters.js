const skillRows = document.getElementById('candidate-skill-rows');
const addSkill = document.getElementById('candidate-add-skill');

if (skillRows && addSkill) {
    const maxSkills = Number(skillRows.dataset.max);

    const refreshButtons = () => {
        const count = skillRows.children.length;
        addSkill.disabled = count >= maxSkills;
        skillRows.querySelectorAll('[data-remove-skill]').forEach(button => {
            button.hidden = false;
            button.disabled = count === 1;
        });
    };

    addSkill.hidden = false;
    addSkill.addEventListener('click', () => {
        const row = skillRows.firstElementChild.cloneNode(true);
        const skill = row.querySelector('[name="skill"]');
        skill.value = '';
        row.querySelector('[name="level"]').value = '1';
        skillRows.append(row);
        refreshButtons();
        skill.focus();
    });

    skillRows.addEventListener('click', event => {
        const remove = event.target.closest('[data-remove-skill]');
        if (remove) {
            remove.closest('[data-skill-row]').remove();
            refreshButtons();
            addSkill.focus();
        }
    });

    refreshButtons();
}
