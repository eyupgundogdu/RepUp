// Turns the onboarding form into four steps. Without JavaScript the form still works as one page.
(function () {
  var form = document.getElementById('onboarding');
  if (!form) return;
  var steps = Array.prototype.slice.call(form.querySelectorAll('.step'));
  var back = document.getElementById('step-back');
  var next = document.getElementById('step-next');
  var submit = document.getElementById('step-submit');
  var status = document.getElementById('step-status');

  // Start at the first step with an error, or the first unanswered one.
  var current = steps.findIndex(function (s) { return s.querySelector('.field-error'); });
  if (current < 0) current = 0;

  function answered(step) { return !!step.querySelector('input:checked'); }

  function show(index) {
    current = index;
    steps.forEach(function (s, i) { s.hidden = i !== index; });
    back.hidden = index === 0;
    next.hidden = index === steps.length - 1;
    submit.hidden = index !== steps.length - 1;
    next.disabled = !answered(steps[index]);
    status.textContent = 'Step ' + (index + 1) + ' of ' + steps.length;
  }

  form.addEventListener('change', function () { next.disabled = !answered(steps[current]); });
  next.addEventListener('click', function () {
    if (!answered(steps[current])) return;
    show(current + 1);
    steps[current].querySelector('input').focus();
  });
  back.addEventListener('click', function () { show(current - 1); });

  show(current);
})();
