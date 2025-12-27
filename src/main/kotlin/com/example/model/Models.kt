package com.example.model

import kotlinx.serialization.Serializable

@Serializable
data class PatientEntry(
    val id: String? = null,
    val text: String,
    val diagnosedDiseases: List<String> = emptyList(),
    val therapies: List<String> = emptyList()
)

@Serializable
data class ICD10Code(
    val code: String,
    val description: String
)

@Serializable
data class MedicalAnalysisResponse(
    val insuranceType: String,
    val icd10Codes: List<ICD10Code>,
    val gebuehProposals: List<GebuehProposal>
)

@Serializable
data class GebuehProposal(
    val code: String,
    val description: String,
    val price: Double
)
