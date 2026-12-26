import { useEffect } from "react";
import { Link } from "react-router-dom";
import RankingDemo from "../components/RankingDemo";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";
import "@fontsource-variable/bricolage-grotesque";
import "../styles/home.css";

export default function Home() {
  const { token } = useAuth();

  // The free API host sleeps when idle; start waking it while the visitor reads.
  useEffect(() => {
    api.wake();
  }, []);

  return (
    <div className="home">
      <header className="homeBar">
        <div className="homeNav">
          <Link to="/" className="homeBrand">
            <span className="sidebarLogoMark" aria-hidden="true">ST</span>
            Student Tasks
          </Link>
          <nav>
            <Link to={token ? "/dashboard" : "/login"} className="homeBarLink">
              {token ? "Dashboard" : "Log in"}
            </Link>
          </nav>
        </div>
      </header>

      <main>
        <section className="homeHero">
          <div>
            <h1>Know what to work on first.</h1>
            <p>
              Add your assignments with a due date and priority. Student Tasks puts them in order,
              tells you why, and plans your study time for the week.
            </p>
            <Link className="homeCta" to={token ? "/dashboard" : "/register"}>
              {token ? "Go to your dashboard" : "Create an account"}
            </Link>
          </div>
          <RankingDemo />
        </section>

        <section className="homeDetails">
          <div>
            <h2>A reason for every rank</h2>
            <p>Deadlines and priority set the starting order. Claude then reads your task details, so a final can outrank a reading due the same day, and explains each choice in a sentence.</p>
          </div>
          <div>
            <h2>A week you can follow</h2>
            <p>Turn the list into a seven-day study schedule. Nothing is planned after its due date, and no day goes over the study hours allowed.</p>
          </div>
          <div>
            <h2>Works without the AI</h2>
            <p>If Claude is unavailable, your tasks are still ranked and scheduled by a fixed formula, the same one running in the list above. The dashboard always says which one you're seeing.</p>
          </div>
        </section>
      </main>

      <footer className="homeFooter">
        <p>Started as a COSC 412 team project and continued by Oluwaseyi Salisu.</p>
        <a href="https://github.com/iiamSeyi/student-task-manager">View the code on GitHub</a>
      </footer>
    </div>
  );
}
