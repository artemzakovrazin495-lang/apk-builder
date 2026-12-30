package com.horic.messenger.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

data class AuthBody(val phone:String, val password:String, val display_name:String?=null, val invite_code:String?=null)
data class Token(val access_token:String, val token_type:String="bearer")
data class Profile(val id:Int, val phone:String, val display_name:String, val show_phone:Boolean)
data class ProfilePatch(val display_name:String?=null, val show_phone:Boolean?=null)
data class Invite(val code:String)
data class LookupBody(val phone:String)
data class Chat(val id:Int, val display_name:String, val last_message:String)
data class MessageBody(val recipient_id:Int, val body:String)
data class Msg(val id:Int, val sender_id:Int, val recipient_id:Int, val body:String, val created_at:String)

interface Api {
    @POST("auth/register") suspend fun register(@Body body:AuthBody):Token
    @POST("auth/login") suspend fun login(@Body body:AuthBody):Token
    @GET("me") suspend fun me(@Header("Authorization") auth:String):Profile
    @PATCH("me") suspend fun update(@Header("Authorization") auth:String, @Body body:ProfilePatch):Profile
    @POST("invites") suspend fun invite(@Header("Authorization") auth:String):Invite
    @POST("users/lookup") suspend fun lookup(@Header("Authorization") auth:String, @Body body:LookupBody):Map<String,Any>
    @GET("chats") suspend fun chats(@Header("Authorization") auth:String):List<Chat>
    @GET("messages/{id}") suspend fun messages(@Header("Authorization") auth:String, @Path("id") id:Int):List<Msg>
    @POST("messages") suspend fun send(@Header("Authorization") auth:String, @Body body:MessageBody):Msg
}

object ApiFactory {
    // Эмулятор: 10.0.2.2. Для телефона укажите IP компьютера или HTTPS URL backend.
    const val BASE_URL = "http://10.0.2.2:8000/"
    val api:Api = Retrofit.Builder().baseUrl(BASE_URL).addConverterFactory(GsonConverterFactory.create()).build().create(Api::class.java)
}
