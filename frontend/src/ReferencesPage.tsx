const references = [
  {
    id: 1,
    title: "Combinatorial test suites generation strategy utilizing the whale optimization algorithm",
    citation: (
      <>
        Hassan, A. A., Abdullah, S., Zamli, K. Z., &amp; Razali, R. (2020). Combinatorial test suites generation
        strategy utilizing the whale optimization algorithm. <em>IEEE Access, 8</em>, 192288-192303.
      </>
    ),
    link: "https://ieeexplore.ieee.org/stamp/stamp.jsp?arnumber=9234407"
  },
  {
    id: 2,
    title: "Whale Optimization Algorithm Strategies for Higher Interaction Strength T-Way Testing",
    citation: (
      <>
        Hassan, A. A., Abdullah, S., Zamli, K. Z., &amp; Razali, R. (2022). Whale Optimization Algorithm Strategies
        for Higher Interaction Strength T-Way Testing. <em>Computers, Materials &amp; Continua, 73</em>(1).
      </>
    ),
    link:
      "https://www.researchgate.net/profile/Ali-Hassan-41/publication/360683728_Whale_Optimization_Algorithm_Strategies_for_Higher_Interaction_Strength_T-Way_Testing/links/6291b3d5c660ab61f84b255d/Whale-Optimization-Algorithm-Strategies-for-Higher-Interaction-Strength-T-Way-Testing.pdf?__cf_chl_f_tk=tS7dT9G_PHLHFK7LvVcndK2bmQK8Qr0npbM0EsvHmDk-1783186717-1.0.1.1-9S2vIKXWeS6PoiQkWDgVWYFoYKOiZDybVuG7nChQkYU"
  },
  {
    id: 3,
    title: "Q-learning whale optimization algorithm for test suite generation with constraints support",
    citation: (
      <>
        Hassan, A. A., Abdullah, S., Zamli, K. Z., &amp; Razali, R. (2023). Q-learning whale optimization algorithm
        for test suite generation with constraints support. <em>Neural Computing and Applications, 35</em>(34),
        24069-24090.
      </>
    ),
    link:
      "https://www.researchgate.net/profile/Ali-Hassan-41/publication/374003416_Q-learning_whale_optimization_algorithm_for_test_suite_generation_with_constraints_support/links/6509ce5c61f18040c20d4df9/Q-learning-whale-optimization-algorithm-for-test-suite-generation-with-constraints-support.pdf"
  }
];

export function ReferencesPage() {
  return (
    <section className="references-shell">
      <div className="references-hero">
        <div>
          <p className="panel-kicker">References</p>
          <h2>Research publications behind this project</h2>
          <p>
            These publications present the core ideas, optimization strategies, and constraints-aware extensions that
            inform this combinatorial test suite generator.
          </p>
        </div>
      </div>

      <div className="references-list">
        {references.map((reference) => (
          <article key={reference.id} className="reference-card">
            <div className="reference-index">[{reference.id}]</div>
            <div className="reference-body">
              <p className="reference-citation">{reference.citation}</p>
              <a className="reference-link" href={reference.link} target="_blank" rel="noreferrer">
                View publication
              </a>
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
