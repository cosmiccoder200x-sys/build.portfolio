package com.example.data.model

object HtmlPortfolioGenerator {

    fun generateHtml(resume: AtsResume, template: String): String {
        val personal = resume.personalInfo
        val contactLinks = buildList {
            if (personal.email.isNotBlank()) {
                add("<a href=\"mailto:${personal.email}\" class=\"contact-link\"><svg xmlns=\"http://www.w3.org/2000/svg\" width=\"18\" height=\"18\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z\"/><polyline points=\"22,6 12,13 2,6\"/></svg> ${personal.email}</a>")
            }
            if (personal.phone.isNotBlank()) {
                add("<span class=\"contact-link\"><svg xmlns=\"http://www.w3.org/2000/svg\" width=\"18\" height=\"18\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z\"/></svg> ${personal.phone}</span>")
            }
            if (personal.linkedin.isNotBlank()) {
                val url = if (personal.linkedin.startsWith("http")) personal.linkedin else "https://${personal.linkedin}"
                add("<a href=\"$url\" target=\"_blank\" class=\"contact-link\"><svg xmlns=\"http://www.w3.org/2000/svg\" width=\"18\" height=\"18\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M16 8a6 6 0 0 1 6 6v7h-4v-7a2 2 0 0 0-2-2 2 2 0 0 0-2 2v7h-4v-7a6 6 0 0 1 6-6z\"/><rect x=\"2\" y=\"9\" width=\"4\" height=\"12\"/><circle cx=\"4\" cy=\"4\" r=\"2\"/></svg> LinkedIn</a>")
            }
            if (personal.website.isNotBlank()) {
                val url = if (personal.website.startsWith("http")) personal.website else "https://${personal.website}"
                add("<a href=\"$url\" target=\"_blank\" class=\"contact-link\"><svg xmlns=\"http://www.w3.org/2000/svg\" width=\"18\" height=\"18\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><circle cx=\"12\" cy=\"12\" r=\"10\"/><line x1=\"2\" y1=\"12\" x2=\"22\" y2=\"12\"/><path d=\"M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z\"/></svg> Portfolio</a>")
            }
        }.joinToString("\n")

        val skillsHtml = resume.skills.joinToString("\n") { 
            "<span class=\"skill-tag\">$it</span>" 
        }

        val experienceHtml = resume.workExperiences.joinToString("\n") { exp ->
            val bulletsHtml = exp.bullets.joinToString("\n") { "<li>$it</li>" }
            val locStr = if (exp.location.isNotBlank()) " | ${exp.location}" else ""
            """
            <div class="project-card">
                <div class="project-header">
                    <h3 class="project-title">${exp.role}</h3>
                    <span class="proj-lang">${exp.period}</span>
                </div>
                <p class="project-desc" style="font-weight: 600; color: var(--accent); margin-bottom: 6px;">${exp.company}$locStr</p>
                ${if (exp.description.isNotBlank()) "<p class=\"project-desc\">${exp.description}</p>" else ""}
                ${if (exp.bullets.isNotEmpty()) "<ul class=\"project-bullets\">$bulletsHtml</ul>" else ""}
            </div>
            """.trimIndent()
        }

        val projectsHtml = resume.projects.joinToString("\n") { proj ->
            val bulletsHtml = proj.bullets.joinToString("\n") { 
                "<li>$it</li>" 
            }
            val displayLang = if (proj.primaryLanguage.isNotBlank()) {
                "<span class=\"proj-lang\">${proj.primaryLanguage}</span>"
            } else ""

            val displayUrl = proj.repositoryUrl.replace("https://", "").replace("www.", "")

            """
            <div class="project-card">
                <div class="project-header">
                    <h3 class="project-title">${proj.name}</h3>
                    $displayLang
                </div>
                <p class="project-desc">${proj.description}</p>
                <ul class="project-bullets">
                    $bulletsHtml
                </ul>
                <div class="project-footer">
                    <a href="${proj.repositoryUrl}" target="_blank" class="project-link">
                        <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 19c-5 1.5-5-2.5-7-3m14 6v-3.87a3.37 3.37 0 0 0-.94-2.61c3.14-.35 6.44-1.54 6.44-7A5.44 5.44 0 0 0 20 4.77 5.07 5.07 0 0 0 19.91 1S18.73.65 16 2.48a13.38 13.38 0 0 0-7 0C6.27.65 5.09 1 5.09 1A5.07 5.07 0 0 0 5 4.77a5.44 5.44 0 0 0-1.5 3.78c0 5.42 3.3 6.61 6.44 7A3.37 3.37 0 0 0 9 18.13V22"/></svg>
                        View on GitHub
                    </a>
                </div>
            </div>
            """.trimIndent()
        }

        val style = when (template) {
            "Cosmic Cyber" -> getCosmicCyberStyle()
            "Warm Editorial" -> getWarmEditorialStyle()
            else -> getMinimalSlateStyle()
        }

        return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>${personal.name} | Developer Portfolio</title>
            <link rel="preconnect" href="https://fonts.googleapis.com">
            <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
            ${getFontsLink(template)}
            <style>
                $style
            </style>
        </head>
        <body>
            <div class="container animate-fade-in">
                <header class="header">
                    <h1 class="name">${personal.name}</h1>
                    <p class="subtitle">Software Engineer / Technical Developer</p>
                    <div class="contact-bar">
                        $contactLinks
                    </div>
                </header>

                <main class="main-content">
                    ${if (resume.summary.isNotBlank()) """
                    <section class="section">
                        <h2 class="section-title">About Me</h2>
                        <div class="summary-card">
                            <p class="summary">${resume.summary}</p>
                        </div>
                    </section>
                    """.trimIndent() else ""}

                    ${if (resume.skills.isNotEmpty()) """
                    <section class="section">
                        <h2 class="section-title">Core Skills</h2>
                        <div class="skills-grid">
                            $skillsHtml
                        </div>
                    </section>
                    """.trimIndent() else ""}

                    ${if (resume.workExperiences.isNotEmpty()) """
                    <section class="section">
                        <h2 class="section-title">Professional Work Experience</h2>
                        <div class="projects-grid">
                            $experienceHtml
                        </div>
                    </section>
                    """.trimIndent() else ""}

                    <section class="section">
                        <h2 class="section-title">Technical Codebases & Projects</h2>
                        <div class="projects-grid">
                            $projectsHtml
                        </div>
                    </section>
                </main>

                <footer class="footer">
                    <p>&copy; ${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)} ${personal.name}. Powered by GitPortfolio ATS Website Engine.</p>
                </footer>
            </div>
        </body>
        </html>
        """.trimIndent()
    }

    private fun getFontsLink(template: String): String {
        return when (template) {
            "Cosmic Cyber" -> """
                <link href="https://fonts.googleapis.com/css2?family=Space+Grotesk:wght@400;500;700&family=JetBrains+Mono:wght@400;600&display=swap" rel="stylesheet">
            """.trimIndent()
            "Warm Editorial" -> """
                <link href="https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,700;1,400&family=Lora:ital,wght@0,400;0,600;1,400&display=swap" rel="stylesheet">
            """.trimIndent()
            else -> """
                <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
            """.trimIndent()
        }
    }

    private fun getMinimalSlateStyle(): String {
        return """
            :root {
                --bg: #f8fafc;
                --text-main: #0f172a;
                --text-muted: #475569;
                --accent: #4f46e5;
                --accent-hover: #4338ca;
                --card-bg: #ffffff;
                --border: #e2e8f0;
                --radius: 12px;
                --shadow: 0 4px 6px -1px rgb(0 0 0 / 0.05), 0 2px 4px -2px rgb(0 0 0 / 0.05);
            }

            * {
                box-sizing: border-box;
                margin: 0;
                padding: 0;
            }

            body {
                font-family: 'Inter', -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                background-color: var(--bg);
                color: var(--text-main);
                line-height: 1.6;
                padding: 40px 20px;
            }

            .container {
                max-width: 800px;
                margin: 0 auto;
            }

            .animate-fade-in {
                animation: fadeIn 0.6s ease-out;
            }

            @keyframes fadeIn {
                from { opacity: 0; transform: translateY(10px); }
                to { opacity: 1; transform: translateY(0); }
            }

            .header {
                text-align: center;
                margin-bottom: 40px;
                padding-bottom: 30px;
                border-bottom: 2px solid var(--border);
            }

            .name {
                font-size: 2.5rem;
                font-weight: 800;
                letter-spacing: -0.05em;
                color: var(--text-main);
                margin-bottom: 8px;
            }

            .subtitle {
                font-size: 1.1rem;
                color: var(--accent);
                font-weight: 600;
                margin-bottom: 16px;
            }

            .contact-bar {
                display: flex;
                flex-wrap: wrap;
                justify-content: center;
                gap: 16px;
            }

            .contact-link {
                display: inline-flex;
                align-items: center;
                gap: 6px;
                color: var(--text-muted);
                text-decoration: none;
                font-size: 0.9rem;
                font-weight: 500;
                transition: color 0.2s;
            }

            .contact-link:hover {
                color: var(--accent);
            }

            .section {
                margin-bottom: 35px;
            }

            .section-title {
                font-size: 1.25rem;
                font-weight: 700;
                text-transform: uppercase;
                letter-spacing: 0.05em;
                color: var(--text-main);
                margin-bottom: 16px;
                position: relative;
                padding-bottom: 6px;
            }

            .section-title::after {
                content: '';
                position: absolute;
                bottom: 0;
                left: 0;
                width: 40px;
                height: 3px;
                background-color: var(--accent);
                border-radius: 2px;
            }

            .summary-card {
                background-color: var(--card-bg);
                border: 1px solid var(--border);
                border-radius: var(--radius);
                padding: 20px;
                box-shadow: var(--shadow);
            }

            .summary {
                color: var(--text-muted);
                font-size: 1rem;
            }

            .skills-grid {
                display: flex;
                flex-wrap: wrap;
                gap: 8px;
            }

            .skill-tag {
                background-color: var(--card-bg);
                border: 1px solid var(--border);
                color: var(--text-muted);
                padding: 6px 14px;
                border-radius: 20px;
                font-size: 0.85rem;
                font-weight: 600;
                box-shadow: var(--shadow);
                transition: all 0.2s;
            }

            .skill-tag:hover {
                border-color: var(--accent);
                color: var(--accent);
                transform: translateY(-1px);
            }

            .projects-grid {
                display: flex;
                flex-direction: column;
                gap: 20px;
            }

            .project-card {
                background-color: var(--card-bg);
                border: 1px solid var(--border);
                border-radius: var(--radius);
                padding: 24px;
                box-shadow: var(--shadow);
                transition: transform 0.2s, border-color 0.2s;
            }

            .project-card:hover {
                transform: translateY(-2px);
                border-color: var(--border);
            }

            .project-header {
                display: flex;
                justify-content: space-between;
                align-items: center;
                margin-bottom: 10px;
            }

            .project-title {
                font-size: 1.15rem;
                font-weight: 700;
                color: var(--text-main);
            }

            .proj-lang {
                font-size: 0.75rem;
                background-color: #e0e7ff;
                color: #4338ca;
                padding: 4px 8px;
                border-radius: 6px;
                font-weight: 700;
            }

            .project-desc {
                font-size: 0.92rem;
                color: var(--text-muted);
                margin-bottom: 14px;
            }

            .project-bullets {
                list-style: none;
                margin-bottom: 16px;
            }

            .project-bullets li {
                position: relative;
                padding-left: 16px;
                font-size: 0.88rem;
                color: var(--text-muted);
                margin-bottom: 6px;
            }

            .project-bullets li::before {
                content: '•';
                position: absolute;
                left: 0;
                color: var(--accent);
                font-weight: bold;
            }

            .project-footer {
                display: flex;
                justify-content: flex-end;
            }

            .project-link {
                display: inline-flex;
                align-items: center;
                gap: 6px;
                font-size: 0.85rem;
                color: var(--accent);
                font-weight: 600;
                text-decoration: none;
            }

            .project-link:hover {
                text-decoration: underline;
            }

            .footer {
                text-align: center;
                margin-top: 50px;
                padding-top: 20px;
                border-top: 1px solid var(--border);
                font-size: 0.8rem;
                color: var(--text-muted);
            }

            @media (max-width: 600px) {
                body {
                    padding: 24px 12px;
                }
                .name {
                    font-size: 2rem;
                }
                .contact-bar {
                    flex-direction: column;
                    align-items: center;
                    gap: 8px;
                }
            }
        """.trimIndent()
    }

    private fun getCosmicCyberStyle(): String {
        return """
            :root {
                --bg: #090d16;
                --text-main: #f8fafc;
                --text-muted: #94a3b8;
                --accent: #00f5ff;
                --accent-secondary: #bd00ff;
                --card-bg: #111827;
                --border: #1f2937;
                --radius: 12px;
            }

            * {
                box-sizing: border-box;
                margin: 0;
                padding: 0;
            }

            body {
                font-family: 'Space Grotesk', -apple-system, BlinkMacSystemFont, sans-serif;
                background-color: var(--bg);
                color: var(--text-main);
                line-height: 1.6;
                padding: 40px 20px;
                background-image: 
                    linear-gradient(rgba(0, 245, 255, 0.03) 1px, transparent 1px),
                    linear-gradient(90deg, rgba(0, 245, 255, 0.03) 1px, transparent 1px);
                background-size: 40px 40px;
            }

            .container {
                max-width: 800px;
                margin: 0 auto;
            }

            .animate-fade-in {
                animation: fadeIn 0.6s ease-out;
            }

            @keyframes fadeIn {
                from { opacity: 0; transform: translateY(10px); }
                to { opacity: 1; transform: translateY(0); }
            }

            .header {
                text-align: center;
                margin-bottom: 40px;
                padding: 30px;
                background-color: var(--card-bg);
                border: 1px solid var(--border);
                border-radius: var(--radius);
                box-shadow: 0 0 20px rgba(0, 245, 255, 0.05);
            }

            .name {
                font-size: 2.5rem;
                font-weight: 700;
                text-transform: uppercase;
                letter-spacing: -0.02em;
                background: linear-gradient(135deg, var(--accent), var(--accent-secondary));
                -webkit-background-clip: text;
                -webkit-text-fill-color: transparent;
                margin-bottom: 8px;
            }

            .subtitle {
                font-family: 'JetBrains Mono', monospace;
                font-size: 1rem;
                color: var(--accent);
                margin-bottom: 16px;
            }

            .contact-bar {
                display: flex;
                flex-wrap: wrap;
                justify-content: center;
                gap: 16px;
            }

            .contact-link {
                display: inline-flex;
                align-items: center;
                gap: 6px;
                color: var(--text-muted);
                text-decoration: none;
                font-size: 0.85rem;
                font-family: 'JetBrains Mono', monospace;
                transition: color 0.2s;
            }

            .contact-link:hover {
                color: var(--accent);
                text-shadow: 0 0 8px rgba(0, 245, 255, 0.5);
            }

            .section {
                margin-bottom: 35px;
            }

            .section-title {
                font-size: 1.1rem;
                font-weight: 700;
                font-family: 'JetBrains Mono', monospace;
                text-transform: uppercase;
                letter-spacing: 0.1em;
                color: var(--text-main);
                margin-bottom: 16px;
                display: flex;
                align-items: center;
                gap: 10px;
            }

            .section-title::before {
                content: '>';
                color: var(--accent);
                font-weight: bold;
            }

            .summary-card {
                background-color: var(--card-bg);
                border: 1px solid var(--border);
                border-radius: var(--radius);
                padding: 20px;
                position: relative;
                overflow: hidden;
            }

            .summary-card::after {
                content: '';
                position: absolute;
                top: 0;
                left: 0;
                width: 100%;
                height: 2px;
                background: linear-gradient(90deg, var(--accent), var(--accent-secondary));
            }

            .summary {
                color: var(--text-muted);
                font-size: 0.95rem;
            }

            .skills-grid {
                display: flex;
                flex-wrap: wrap;
                gap: 8px;
            }

            .skill-tag {
                background-color: var(--card-bg);
                border: 1px solid var(--border);
                color: var(--accent);
                font-family: 'JetBrains Mono', monospace;
                padding: 6px 14px;
                border-radius: 6px;
                font-size: 0.8rem;
                font-weight: 600;
                transition: all 0.2s;
            }

            .skill-tag:hover {
                background-color: rgba(0, 245, 255, 0.05);
                border-color: var(--accent);
                box-shadow: 0 0 10px rgba(0, 245, 255, 0.2);
                transform: translateY(-1px);
            }

            .projects-grid {
                display: flex;
                flex-direction: column;
                gap: 20px;
            }

            .project-card {
                background-color: var(--card-bg);
                border: 1px solid var(--border);
                border-radius: var(--radius);
                padding: 24px;
                transition: all 0.3s;
            }

            .project-card:hover {
                border-color: var(--accent);
                box-shadow: 0 0 15px rgba(0, 245, 255, 0.1);
                transform: translateY(-2px);
            }

            .project-header {
                display: flex;
                justify-content: space-between;
                align-items: center;
                margin-bottom: 10px;
            }

            .project-title {
                font-size: 1.15rem;
                font-weight: 700;
                color: var(--text-main);
            }

            .proj-lang {
                font-family: 'JetBrains Mono', monospace;
                font-size: 0.7rem;
                border: 1px solid var(--accent-secondary);
                color: var(--accent-secondary);
                padding: 2px 8px;
                border-radius: 4px;
                background-color: rgba(189, 0, 255, 0.05);
            }

            .project-desc {
                font-size: 0.9rem;
                color: var(--text-muted);
                margin-bottom: 14px;
            }

            .project-bullets {
                list-style: none;
                margin-bottom: 16px;
                font-size: 0.85rem;
            }

            .project-bullets li {
                position: relative;
                padding-left: 18px;
                color: var(--text-muted);
                margin-bottom: 6px;
            }

            .project-bullets li::before {
                content: '//';
                position: absolute;
                left: 0;
                color: var(--accent);
                font-weight: bold;
                font-size: 0.8rem;
                font-family: 'JetBrains Mono', monospace;
            }

            .project-footer {
                display: flex;
                justify-content: flex-end;
            }

            .project-link {
                display: inline-flex;
                align-items: center;
                gap: 6px;
                font-size: 0.8rem;
                font-family: 'JetBrains Mono', monospace;
                color: var(--accent);
                text-decoration: none;
                text-transform: uppercase;
                letter-spacing: 0.05em;
            }

            .project-link:hover {
                text-shadow: 0 0 8px rgba(0, 245, 255, 0.5);
            }

            .footer {
                text-align: center;
                margin-top: 50px;
                padding-top: 20px;
                border-top: 1px solid var(--border);
                font-size: 0.75rem;
                font-family: 'JetBrains Mono', monospace;
                color: var(--text-muted);
            }

            @media (max-width: 600px) {
                body {
                    padding: 24px 12px;
                }
                .name {
                    font-size: 2rem;
                }
                .contact-bar {
                    flex-direction: column;
                    align-items: center;
                    gap: 8px;
                }
            }
        """.trimIndent()
    }

    private fun getWarmEditorialStyle(): String {
        return """
            :root {
                --bg: #faf6f0;
                --text-main: #1c1917;
                --text-muted: #57534e;
                --accent: #854d0e;
                --accent-hover: #a16207;
                --card-bg: #fcfbfa;
                --border: #e7e5e4;
                --radius: 4px;
            }

            * {
                box-sizing: border-box;
                margin: 0;
                padding: 0;
            }

            body {
                font-family: 'Lora', Georgia, serif;
                background-color: var(--bg);
                color: var(--text-main);
                line-height: 1.7;
                padding: 50px 24px;
            }

            .container {
                max-width: 750px;
                margin: 0 auto;
            }

            .animate-fade-in {
                animation: fadeIn 0.8s cubic-bezier(0.16, 1, 0.3, 1);
            }

            @keyframes fadeIn {
                from { opacity: 0; transform: translateY(15px); }
                to { opacity: 1; transform: translateY(0); }
            }

            .header {
                text-align: center;
                margin-bottom: 50px;
                padding-bottom: 30px;
                border-bottom: 1px solid var(--border);
            }

            .name {
                font-family: 'Playfair Display', serif;
                font-size: 3rem;
                font-weight: 400;
                letter-spacing: -0.01em;
                color: var(--text-main);
                margin-bottom: 12px;
            }

            .subtitle {
                font-family: 'Playfair Display', serif;
                font-style: italic;
                font-size: 1.25rem;
                color: var(--accent);
                margin-bottom: 20px;
            }

            .contact-bar {
                display: flex;
                flex-wrap: wrap;
                justify-content: center;
                gap: 20px;
            }

            .contact-link {
                display: inline-flex;
                align-items: center;
                gap: 6px;
                color: var(--text-muted);
                text-decoration: none;
                font-size: 0.9rem;
                transition: color 0.2s;
            }

            .contact-link:hover {
                color: var(--accent);
                text-decoration: underline;
            }

            .section {
                margin-bottom: 45px;
            }

            .section-title {
                font-family: 'Playfair Display', serif;
                font-size: 1.5rem;
                font-weight: 700;
                color: var(--text-main);
                margin-bottom: 18px;
                border-bottom: 1px dashed var(--border);
                padding-bottom: 4px;
            }

            .summary-card {
                padding: 10px 0;
            }

            .summary {
                color: var(--text-muted);
                font-size: 1.05rem;
                text-align: justify;
            }

            .skills-grid {
                display: flex;
                flex-wrap: wrap;
                gap: 10px;
            }

            .skill-tag {
                background-color: var(--card-bg);
                border: 1px solid var(--border);
                color: var(--text-main);
                padding: 4px 14px;
                border-radius: var(--radius);
                font-size: 0.88rem;
                transition: all 0.2s;
            }

            .skill-tag:hover {
                background-color: var(--accent);
                color: #ffffff;
                border-color: var(--accent);
            }

            .projects-grid {
                display: flex;
                flex-direction: column;
                gap: 30px;
            }

            .project-card {
                background-color: var(--card-bg);
                border: 1px solid var(--border);
                padding: 24px;
                border-radius: var(--radius);
            }

            .project-header {
                display: flex;
                justify-content: space-between;
                align-items: baseline;
                margin-bottom: 12px;
                border-bottom: 1px solid var(--border);
                padding-bottom: 6px;
            }

            .project-title {
                font-family: 'Playfair Display', serif;
                font-size: 1.3rem;
                font-weight: 700;
                color: var(--text-main);
            }

            .proj-lang {
                font-size: 0.75rem;
                font-style: italic;
                color: var(--accent);
                font-weight: 600;
            }

            .project-desc {
                font-size: 0.95rem;
                color: var(--text-muted);
                margin-bottom: 14px;
            }

            .project-bullets {
                list-style: square;
                margin-left: 20px;
                margin-bottom: 16px;
            }

            .project-bullets li {
                font-size: 0.9rem;
                color: var(--text-muted);
                margin-bottom: 6px;
            }

            .project-footer {
                display: flex;
                justify-content: flex-end;
            }

            .project-link {
                display: inline-flex;
                align-items: center;
                gap: 6px;
                font-size: 0.85rem;
                color: var(--accent);
                text-decoration: none;
                font-style: italic;
            }

            .project-link:hover {
                color: var(--accent-hover);
                text-decoration: underline;
            }

            .footer {
                text-align: center;
                margin-top: 60px;
                padding-top: 30px;
                border-top: 1px solid var(--border);
                font-size: 0.85rem;
                color: var(--text-muted);
                font-style: italic;
            }

            @media (max-width: 600px) {
                body {
                    padding: 30px 16px;
                }
                .name {
                    font-size: 2.2rem;
                }
                .contact-bar {
                    flex-direction: column;
                    align-items: center;
                    gap: 10px;
                }
            }
        """.trimIndent()
    }
}
